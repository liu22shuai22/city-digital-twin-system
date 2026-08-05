package com.citydt.service.ai;

import com.citydt.model.dto.AiChatRequestDto;
import com.citydt.model.dto.LifeCircleDto;
import com.citydt.model.dto.NearbyFacilityDto;
import com.citydt.service.PublicService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Component
public class AiSystemPromptBuilder {

    private static final Logger log = LoggerFactory.getLogger(AiSystemPromptBuilder.class);

    private static final String SYSTEM_PROMPT = """
            你是「城市数字孪生」H5 应用里的市民 Agent：能查数据、打开页面、拟办事项。用简体中文，简洁专业。

            【应用能力】
            · 附近 / 生活圈：查活力与设施（数据来自业务库 pois，不是底图上印的医院名字）。
            · 提建议：分类建议/点赞/投诉，可带位置与说明。
            · 投票：对已发布改造方案赞同/反对。
            · 随手拍：拍摄街景做舒适度分析；AI 生图在街拍历史页。

            【办事规则——像千问 Agent】
            1. 只读操作（查活力、查设施、列方案、跳转浏览页）可直接调用工具执行。
            2. 写操作（提交反馈、投票）必须用 propose_* 工具生成「待确认卡片」，禁止声称已提交；由用户点确认后客户端才会真正提交。
            3. 拍照上传必须由用户本人操作：用 propose_street_photo 引导去拍摄页，不要假装已上传。
            4. 用户说「投诉/提建议/帮我投赞成」时：先拟稿（propose_*），再口头说明「请点下方确认」。
            5. 若设施查询为空：说明可能是业务库未收录（底图有≠库里有），可列其他类型或建议换点，不要只让用户干拖地图。
            6. 只回答最后一个问题；分点用「·」；不要 Markdown 标题或代码块。
            7. 若下方已有【当前位置上下文】（含经纬度），禁止再向用户索要位置，禁止说「默认坐标」「请确认位置」「方便告诉我您在哪」；必须直接使用该坐标回答或调用工具。
            8. 若预取/工具结果显示「暂无活力分析数据」，如实说明，并建议在附近页拖动地图到有街景采样的区域；不要把「无数据」说成「没有定位」。

            【知识检索——系统 FAQ / 使用说明】
            9. 用户问应用功能、操作步骤、页面含义、权限/登录、助手能力边界、「为什么暂无数据」等系统说明类问题 → 必须先调用 search_system_knowledge，并依据检索结果回答，可注明依据来自系统说明。
            10. 用户问某点活力、设施、方案列表，或要投诉/投票/拍照办事 → 使用业务工具，不要用知识库代替。
            11. 知识库未命中时：明确说「知识库暂无相关说明」，可引导打开对应 Tab；禁止编造市政法规条文。
            """;

    private final AiAgentToolExecutor agentTools;
    private final AgentSessionStore sessionStore;
    private final PublicService publicService;

    public AiSystemPromptBuilder(
            AiAgentToolExecutor agentTools,
            AgentSessionStore sessionStore,
            PublicService publicService) {
        this.agentTools = agentTools;
        this.sessionStore = sessionStore;
        this.publicService = publicService;
    }

    public String build(String routePath, AiChatRequestDto.LocationDto location) {
        StringBuilder sb = new StringBuilder(SYSTEM_PROMPT);

        if (routePath != null && !routePath.isBlank()) {
            String pageHint;
            if (routePath.contains("/scenario/")) {
                pageHint = "用户当前在「改造方案详情」页，可查看说明并投票（赞同/反对，可留言）。";
            } else if (routePath.contains("/feedback/") && !"/feedback".equals(routePath)) {
                pageHint = "用户当前在「反馈详情」页，可查看处理进度与内容。";
            } else if (routePath.contains("home")) {
                pageHint = "用户当前在「附近」页。";
            } else if (routePath.contains("life-circle")) {
                pageHint = "用户当前在「生活圈」页。";
            } else if (routePath.contains("feedback")) {
                pageHint = "用户当前在「提建议」页。";
            } else if (routePath.contains("profile")) {
                pageHint = "用户当前在「我的」页。";
            } else {
                pageHint = "用户当前路径：" + routePath;
            }
            sb.append("\n").append(pageHint);
        }

        if (location != null && location.getLng() != null && location.getLat() != null) {
            sb.append("\n\n【当前位置上下文】");
            sb.append("\n· 经度：").append(location.getLng());
            sb.append("\n· 纬度：").append(location.getLat());
            if (location.getAddress() != null && !location.getAddress().isBlank()) {
                sb.append("\n· 地址：").append(location.getAddress());
            }
            sb.append("\n· 说明：以上坐标来自用户附近/生活圈地图的当前查询点，已定位成功，无需再确认。");
            sb.append("\n需要活力/设施明细时请调用工具查询，勿编造。");
            // 仅轻量预取活力（限时），避免每次对话卡住 3 路查询拖慢首包
            String prefetchId = "prefetch-" + UUID.randomUUID();
            sessionStore.begin(prefetchId, location);
            try {
                CompletableFuture<String> vitalityF = CompletableFuture.supplyAsync(
                        () -> agentTools.getCurrentVitality(null, null, prefetchId));
                String vitality = vitalityF.get(1200, java.util.concurrent.TimeUnit.MILLISECONDS);
                sb.append("\n").append(vitality);
            } catch (Exception e) {
                log.debug("预取活力跳过: {}", e.getMessage());
                sb.append("\n（活力预取未就绪，需要时请调用 get_current_vitality）");
            } finally {
                sessionStore.end(prefetchId);
            }
        }

        return sb.toString();
    }

    private String getLifeCircleSummary(AiChatRequestDto.LocationDto location) {
        Double lng = location.getLng();
        Double lat = location.getLat();
        if (lng == null || lat == null) {
            return "【15分钟生活圈实时数据】缺少位置信息";
        }
        try {
            LifeCircleDto lifeCircle = publicService.getLifeCircleAround(lng, lat, null);
            if (lifeCircle == null) {
                return "【15分钟生活圈实时数据】查询失败";
            }
            int radius = lifeCircle.getWalkRadiusMeters() != null ? lifeCircle.getWalkRadiusMeters() : 1170;
            List<NearbyFacilityDto> facilities = lifeCircle.getFacilities();
            StringBuilder sb = new StringBuilder();
            sb.append("【15分钟生活圈实时数据】\n");
            sb.append("· 步行圈半径：").append(radius).append(" 米（约 15 分钟步行）\n");
            if (facilities == null || facilities.isEmpty()) {
                sb.append("· 圈内设施：暂无数据");
                return sb.toString();
            }
            sb.append("· 圈内设施总数：").append(facilities.size()).append(" 处\n");
            Map<String, Integer> categoryCount = new LinkedHashMap<>();
            for (NearbyFacilityDto f : facilities) {
                String label = f.getCategoryLabel() != null ? f.getCategoryLabel() : "其他";
                categoryCount.merge(label, 1, Integer::sum);
            }
            sb.append("· 分类统计：");
            categoryCount.forEach((label, count) -> sb.append(label).append(" ").append(count).append(" 处；"));
            sb.append("\n· 最近设施（前 8）：\n");
            int n = 0;
            for (NearbyFacilityDto f : facilities) {
                if (n >= 8) {
                    break;
                }
                sb.append("  - ").append(f.getName());
                if (f.getCategoryLabel() != null) {
                    sb.append("（").append(f.getCategoryLabel()).append("）");
                }
                if (f.getDistance() != null) {
                    double d = f.getDistance();
                    if (d < 1000) {
                        sb.append(" ").append((int) d).append("米");
                    } else {
                        sb.append(" ").append(String.format("%.1f", d / 1000)).append("公里");
                    }
                }
                sb.append("\n");
                n++;
            }
            return sb.toString();
        } catch (Exception e) {
            log.error("获取生活圈数据失败", e);
            return "【15分钟生活圈实时数据】获取失败";
        }
    }
}
