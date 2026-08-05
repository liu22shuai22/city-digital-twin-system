package com.citydt.service.ai;

import com.citydt.model.dto.AiChatRequestDto;
import com.citydt.model.dto.LifeCircleDto;
import com.citydt.model.dto.NearbyFacilityDto;
import com.citydt.model.dto.PublicScenarioDto;
import com.citydt.model.dto.VitalityAroundDto;
import com.citydt.model.dto.VitalityMapDto;
import com.citydt.service.PublicService;
import com.citydt.service.RoadVitalityService;
import com.citydt.service.VitalityService;
import com.citydt.util.FacilityTypeSupport;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 市民 Agent 工具集（LangChain4j {@link Tool}）。写操作仅返回确认卡 JSON，不直接落库。
 */
@Component
public class AiAgentToolExecutor {

    private static final Logger log = LoggerFactory.getLogger(AiAgentToolExecutor.class);

    private final VitalityService vitalityService;
    private final RoadVitalityService roadVitalityService;
    private final PublicService publicService;
    private final AgentSessionStore sessionStore;
    private final ObjectMapper objectMapper;
    private final SystemKnowledgeService systemKnowledgeService;

    public AiAgentToolExecutor(
            VitalityService vitalityService,
            RoadVitalityService roadVitalityService,
            PublicService publicService,
            AgentSessionStore sessionStore,
            ObjectMapper objectMapper,
            SystemKnowledgeService systemKnowledgeService) {
        this.vitalityService = vitalityService;
        this.roadVitalityService = roadVitalityService;
        this.publicService = publicService;
        this.sessionStore = sessionStore;
        this.objectMapper = objectMapper;
        this.systemKnowledgeService = systemKnowledgeService;
    }

    @Tool(name = "search_system_knowledge",
            value = "检索本应用使用说明与 FAQ。用户问「怎么用/有什么功能/为什么暂无数据/助手能做什么/如何提建议」等系统类问题时必须先调用；不要用它查活力分数或设施列表。")
    public String searchSystemKnowledge(
            @P(value = "query", required = true) String query) {
        try {
            return systemKnowledgeService.search(query);
        } catch (Exception e) {
            log.warn("系统知识检索异常: {}", e.getMessage());
            return "知识库检索暂时失败，请引导用户打开对应页面，不要编造未检索到的政策条文。";
        }
    }

    @Tool(name = "get_current_vitality", value = "查询指定或当前位置的活力分、绿视率。用户问「这里活力怎么样」时调用。")
    public String getCurrentVitality(
            @P(value = "lng", required = false) Double lng,
            @P(value = "lat", required = false) Double lat,
            @ToolMemoryId String memoryId) {
        AiChatRequestDto.LocationDto location = sessionStore.getLocation(memoryId);
        Double useLng = lng != null ? lng : (location != null ? location.getLng() : null);
        Double useLat = lat != null ? lat : (location != null ? location.getLat() : null);

        if (useLng == null || useLat == null) {
            return "无法获取活力数据：缺少位置信息";
        }

        try {
            VitalityAroundDto vitalityData = roadVitalityService.getRoadVitalityAround(useLng, useLat, 500.0);

            if (vitalityData == null) {
                return "当前位置暂无活力分析数据，建议您移动地图到有街景数据的区域查询。";
            }

            if (!Boolean.TRUE.equals(vitalityData.getHasVitalityData())) {
                StringBuilder sb = new StringBuilder();
                sb.append("当前位置暂无活力分析数据。");

                if (vitalityData.getNearestSampleDistanceM() != null) {
                    double distanceM = vitalityData.getNearestSampleDistanceM();
                    String distanceText = distanceM < 1000
                            ? distanceM + "米"
                            : String.format("%.1f公里", distanceM / 1000);

                    sb.append("\n· 最近有数据的区域距离此处约 ").append(distanceText);

                    if (vitalityData.getNearestSampleLng() != null && vitalityData.getNearestSampleLat() != null) {
                        sb.append("\n· 建议您可以在地图上移动到该位置查询活力分析。");
                    }
                }

                return sb.toString();
            }

            StringBuilder sb = new StringBuilder();
            sb.append("【当前位置活力数据】\n");
            if (vitalityData.getVitalityScore() != null) {
                sb.append("· 活力分：").append(vitalityData.getVitalityScore().intValue()).append("\n");
            }
            if (vitalityData.getGreenViewLabel() != null) {
                sb.append("· 绿化：").append(vitalityData.getGreenViewLabel()).append("\n");
            }
            if (vitalityData.getStreetSampleCount() != null) {
                sb.append("· 采样点：").append(vitalityData.getStreetSampleCount()).append("个");
            }
            if (vitalityData.getOverallSuggestion() != null) {
                sb.append("\n· 建议：").append(vitalityData.getOverallSuggestion());
            }

            return sb.toString();
        } catch (Exception e) {
            log.error("获取活力数据失败", e);
            return "获取活力数据失败";
        }
    }

    @Tool(name = "get_nearby_facilities",
            value = "查询附近设施列表。type 可用 hospital/医院、school/学校、park/公园、supermarket/超市。用户问「附近有什么」「周围有没有医院」时调用。")
    public String getNearbyFacilities(
            @P(value = "lng", required = false) Double lng,
            @P(value = "lat", required = false) Double lat,
            @P(value = "type", required = false) String type,
            @P(value = "limit", required = false) Integer limit,
            @ToolMemoryId String memoryId) {
        AiChatRequestDto.LocationDto location = sessionStore.getLocation(memoryId);
        Double useLng = lng != null ? lng : (location != null ? location.getLng() : null);
        Double useLat = lat != null ? lat : (location != null ? location.getLat() : null);
        int useLimit = limit != null ? limit : 5;

        if (useLng == null || useLat == null) {
            return "无法获取设施数据：缺少位置信息";
        }

        try {
            LifeCircleDto lifeCircleData = publicService.getLifeCircleAround(useLng, useLat, type);
            List<NearbyFacilityDto> facilities = lifeCircleData != null ? lifeCircleData.getFacilities() : null;

            if ((facilities == null || facilities.isEmpty()) && type != null && !type.isBlank()) {
                LifeCircleDto all = publicService.getLifeCircleAround(useLng, useLat, null);
                List<NearbyFacilityDto> allList = all != null ? all.getFacilities() : null;
                if (allList != null && !allList.isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    sb.append("【附近设施】指定类型「").append(type).append("」在步行圈内暂无；圈内其他设施如下：\n");
                    int count = 0;
                    for (NearbyFacilityDto facility : allList) {
                        if (count >= useLimit) {
                            break;
                        }
                        appendFacilityLine(sb, facility);
                        count++;
                    }
                    sb.append("可建议用户改看这些类型，或稍扩大范围。");
                    return sb.toString();
                }
                return "当前位置附近业务库暂无设施数据（含「" + type + "」）。底图上看到的医院名可能来自地图商，未写入 pois 表。";
            }

            if (facilities == null || facilities.isEmpty()) {
                return "当前位置附近业务库暂无设施数据。底图标注≠业务库收录，可换有演示数据的区域或导入 POI。";
            }

            StringBuilder sb = new StringBuilder();
            sb.append("【附近设施】");
            if (type != null && !type.isBlank()) {
                sb.append("（筛选：").append(type).append("）");
            }
            sb.append("\n");

            int count = 0;
            for (NearbyFacilityDto facility : facilities) {
                if (count >= useLimit) {
                    break;
                }
                appendFacilityLine(sb, facility);
                count++;
            }

            if (count == 0) {
                sb.append("暂无设施数据");
            }

            return sb.toString();
        } catch (Exception e) {
            log.error("获取设施数据失败", e);
            return "获取设施数据失败";
        }
    }

    @Tool(name = "get_city_vitality", value = "按 bbox 查询区域平均活力与绿视率。")
    public String getCityVitality(
            @P("minLng") Double minLng,
            @P("minLat") Double minLat,
            @P("maxLng") Double maxLng,
            @P("maxLat") Double maxLat) {
        if (minLng == null || minLat == null || maxLng == null || maxLat == null) {
            return "get_city_vitality 需要 minLng/minLat/maxLng/maxLat";
        }
        try {
            List<VitalityMapDto> data = vitalityService.getVitalityMapData(minLng, minLat, maxLng, maxLat);
            if (data == null || data.isEmpty()) {
                return "该范围内暂无活力采样数据";
            }
            double avgVitality = data.stream()
                    .map(VitalityMapDto::getVitalityScore)
                    .filter(score -> score != null)
                    .mapToDouble(Float::doubleValue)
                    .average()
                    .orElse(0.0);
            double avgGreen = data.stream()
                    .map(VitalityMapDto::getGreenRatio)
                    .filter(ratio -> ratio != null)
                    .mapToDouble(Float::doubleValue)
                    .average()
                    .orElse(0.0);
            return String.format("区域平均活力分: %.2f, 平均绿视率: %.2f%%, 包含采样点: %d",
                    avgVitality, avgGreen * 100, data.size());
        } catch (Exception e) {
            log.error("查询区域活力失败", e);
            return "查询区域活力失败，请稍后重试";
        }
    }

    @Tool(name = "navigate_app", value = "打开应用内页面。用户说「打开生活圈/去提建议/看我的/去拍照/AI生图」时必须调用。")
    public String navigateApp(
            @P(value = "page", required = true) String page) throws Exception {
        String normalized = page == null ? "home" : page.trim().toLowerCase();
        String path = switch (normalized) {
            case "life-circle", "lifecircle", "生活圈" -> "/life-circle";
            case "feedback", "提建议", "投诉" -> "/feedback";
            case "profile", "我的" -> "/profile";
            case "photo", "随手拍" -> "/photo";
            case "photo-history", "街拍", "ai生图" -> "/photo-history";
            default -> "/home";
        };
        ObjectNode root = objectMapper.createObjectNode();
        root.put("ok", true);
        root.put("message", "已请求打开页面 " + path);
        ObjectNode action = root.putObject("client_action");
        action.put("name", "navigate");
        action.put("path", path);
        return objectMapper.writeValueAsString(root);
    }

    @Tool(name = "open_feedback", value = "仅打开提建议页并预填，不提交。若用户明确要提交，改用 propose_feedback。")
    public String openFeedback(
            @P(value = "category", required = false) String category,
            @P(value = "content", required = false) String content,
            @ToolMemoryId String memoryId) throws Exception {
        AiChatRequestDto.LocationDto location = sessionStore.getLocation(memoryId);
        String useCategory = category == null ? "建议" : category;
        if (!List.of("建议", "点赞", "投诉").contains(useCategory)) {
            useCategory = "建议";
        }
        String useContent = content == null ? "" : content;
        ObjectNode root = objectMapper.createObjectNode();
        root.put("ok", true);
        root.put("message", "已打开提建议并预填分类：" + useCategory);
        ObjectNode action = root.putObject("client_action");
        action.put("name", "navigate");
        action.put("path", "/feedback");
        ObjectNode query = action.putObject("query");
        query.put("category", useCategory);
        if (!useContent.isBlank()) {
            query.put("content", useContent.length() > 200 ? useContent.substring(0, 200) : useContent);
        }
        if (location != null && location.getLng() != null && location.getLat() != null) {
            query.put("lng", String.valueOf(location.getLng()));
            query.put("lat", String.valueOf(location.getLat()));
        }
        return objectMapper.writeValueAsString(root);
    }

    @Tool(name = "open_life_circle",
            value = "打开生活圈。category 用 hospital/医院、school/学校、park/公园、supermarket/超市（英文 code 优先）。")
    public String openLifeCircle(
            @P(value = "category", required = false) String category,
            @P(value = "lng", required = false) Double lng,
            @P(value = "lat", required = false) Double lat,
            @ToolMemoryId String memoryId) throws Exception {
        AiChatRequestDto.LocationDto location = sessionStore.getLocation(memoryId);
        String useCategory = FacilityTypeSupport.normalizeLifeCircleTabCode(category == null ? "" : category);
        ObjectNode root = objectMapper.createObjectNode();
        root.put("ok", true);
        root.put("message", "已打开生活圈" + (useCategory.isBlank() ? "" : "并筛选：" + useCategory));
        ObjectNode action = root.putObject("client_action");
        action.put("name", "navigate");
        action.put("path", "/life-circle");
        ObjectNode query = action.putObject("query");
        if (!useCategory.isBlank()) {
            query.put("category", useCategory);
        }
        Double useLng = lng != null ? lng : (location != null ? location.getLng() : null);
        Double useLat = lat != null ? lat : (location != null ? location.getLat() : null);
        if (useLng != null && useLat != null) {
            query.put("lng", String.valueOf(useLng));
            query.put("lat", String.valueOf(useLat));
            query.put("title", "助手定位");
        }
        return objectMapper.writeValueAsString(root);
    }

    @Tool(name = "set_map_location", value = "把附近页地图定位到指定坐标。用户说「帮我定位到这里/看这个点」时调用。")
    public String setMapLocation(
            @P(value = "lng", required = false) Double lng,
            @P(value = "lat", required = false) Double lat,
            @P(value = "title", required = false) String title,
            @ToolMemoryId String memoryId) throws Exception {
        AiChatRequestDto.LocationDto location = sessionStore.getLocation(memoryId);
        Double useLng = lng != null ? lng : (location != null ? location.getLng() : null);
        Double useLat = lat != null ? lat : (location != null ? location.getLat() : null);
        if (useLng == null || useLat == null) {
            return "无法定位：缺少经纬度";
        }
        String useTitle = title == null || title.isBlank() ? "助手定位" : title;
        ObjectNode root = objectMapper.createObjectNode();
        root.put("ok", true);
        root.put("message", "已请求将附近页地图定位到目标点");
        ObjectNode action = root.putObject("client_action");
        action.put("name", "navigate");
        action.put("path", "/home");
        action.put("lng", useLng);
        action.put("lat", useLat);
        ObjectNode query = action.putObject("query");
        query.put("lng", String.valueOf(useLng));
        query.put("lat", String.valueOf(useLat));
        query.put("title", useTitle);
        return objectMapper.writeValueAsString(root);
    }

    @Tool(name = "list_scenarios", value = "列出可投票的已发布改造方案（含 id）。用户要投票前必须先调用。")
    public String listScenarios(@ToolMemoryId String memoryId) {
        Long userId = sessionStore.getUserId(memoryId);
        List<PublicScenarioDto> list = publicService.getPublishedScenarios(userId);
        if (list == null || list.isEmpty()) {
            return "当前没有可投票的已发布改造方案。";
        }
        StringBuilder sb = new StringBuilder("【可投票方案】\n");
        int n = 0;
        for (PublicScenarioDto s : list) {
            if (n >= 8) {
                break;
            }
            sb.append("· id=").append(s.getId())
                    .append(" ").append(s.getName() != null ? s.getName() : "未命名");
            if (Boolean.TRUE.equals(s.getHasVoted())) {
                sb.append("（你已投过）");
            }
            if (s.getAgreeCount() != null || s.getDisagreeCount() != null) {
                sb.append(" 赞同").append(s.getAgreeCount() != null ? s.getAgreeCount() : 0)
                        .append("/反对").append(s.getDisagreeCount() != null ? s.getDisagreeCount() : 0);
            }
            sb.append("\n");
            n++;
        }
        sb.append("若用户要投票，请用 propose_vote，并填入上表 id。");
        return sb.toString();
    }

    @Tool(name = "propose_feedback", value = "拟一份反馈草稿并弹出确认卡。用户要投诉/建议/点赞并希望提交时必须用此工具，不会自动提交。")
    public String proposeFeedback(
            @P(value = "category", required = true) String category,
            @P(value = "content", required = true) String content,
            @ToolMemoryId String memoryId) throws Exception {
        AiChatRequestDto.LocationDto location = sessionStore.getLocation(memoryId);
        String useCategory = category == null ? "建议" : category;
        if (!List.of("建议", "点赞", "投诉").contains(useCategory)) {
            useCategory = "建议";
        }
        String useContent = content == null ? "" : content.trim();
        if (useContent.isBlank()) {
            useContent = "希望相关部门关注此处城市环境问题。";
        }
        if (useContent.length() > 200) {
            useContent = useContent.substring(0, 200);
        }

        ObjectNode root = objectMapper.createObjectNode();
        root.put("ok", true);
        root.put("message", "已拟好反馈草稿，等待用户在客户端确认后才会提交");
        ObjectNode action = root.putObject("client_action");
        action.put("name", "confirm");
        action.put("confirmType", "submit_feedback");
        action.put("title", "确认提交反馈");
        action.put("summary", "【" + useCategory + "】" + useContent);
        ObjectNode payload = action.putObject("payload");
        payload.put("category", useCategory);
        payload.put("content", useContent);
        if (location != null && location.getLng() != null && location.getLat() != null) {
            payload.put("lng", location.getLng());
            payload.put("lat", location.getLat());
            if (location.getAddress() != null) {
                payload.put("address", location.getAddress());
            }
        } else {
            payload.put("needLocation", true);
        }
        return objectMapper.writeValueAsString(root);
    }

    @Tool(name = "propose_vote", value = "拟投票确认卡。需 scenarioId（来自 list_scenarios）与 voteType=agree|disagree。不会自动投票。")
    public String proposeVote(
            @P("scenarioId") Long scenarioId,
            @P(value = "voteType", required = true) String voteType,
            @P(value = "scenarioName", required = false) String scenarioName,
            @P(value = "comment", required = false) String comment) throws Exception {
        if (scenarioId == null || scenarioId <= 0) {
            return "propose_vote 需要有效的 scenarioId，请先调用 list_scenarios";
        }
        String useVoteType = voteType == null ? "agree" : voteType.trim().toLowerCase();
        if (!"agree".equals(useVoteType) && !"disagree".equals(useVoteType)) {
            useVoteType = "agree";
        }
        String useComment = comment == null ? "" : comment.trim();
        String name = scenarioName == null || scenarioName.isBlank() ? "方案 #" + scenarioId : scenarioName;

        ObjectNode root = objectMapper.createObjectNode();
        root.put("ok", true);
        root.put("message", "已拟好投票，等待用户确认后才会提交");
        ObjectNode action = root.putObject("client_action");
        action.put("name", "confirm");
        action.put("confirmType", "submit_vote");
        action.put("title", "确认投票");
        action.put("summary", ("agree".equals(useVoteType) ? "赞同" : "反对") + "「" + name + "」"
                + (useComment.isBlank() ? "" : "：" + useComment));
        ObjectNode payload = action.putObject("payload");
        payload.put("scenarioId", scenarioId);
        payload.put("voteType", useVoteType);
        payload.put("scenarioName", name);
        if (!useComment.isBlank()) {
            payload.put("comment", useComment.length() > 100 ? useComment.substring(0, 100) : useComment);
        }
        return objectMapper.writeValueAsString(root);
    }

    @Tool(name = "propose_street_photo", value = "引导用户去随手拍（需确认）。用户说拍照分析街道时调用；不能代替用户上传。")
    public String proposeStreetPhoto(
            @P(value = "tip", required = false) String tip) throws Exception {
        String useTip = tip == null || tip.isBlank()
                ? "请拍摄或从相册选择街景照片，系统将分析舒适度"
                : tip;
        ObjectNode root = objectMapper.createObjectNode();
        root.put("ok", true);
        root.put("message", "已准备街拍引导，需用户确认后打开拍摄页");
        ObjectNode action = root.putObject("client_action");
        action.put("name", "confirm");
        action.put("confirmType", "open_photo");
        action.put("title", "去随手拍");
        action.put("summary", useTip);
        ObjectNode payload = action.putObject("payload");
        payload.put("path", "/photo");
        return objectMapper.writeValueAsString(root);
    }

    private static void appendFacilityLine(StringBuilder sb, NearbyFacilityDto facility) {
        String name = facility.getName();
        String category = facility.getCategoryLabel();
        Double distanceM = facility.getDistance();

        sb.append("· ").append(name);
        if (category != null && !category.isEmpty()) {
            sb.append(" (").append(category).append(")");
        }
        if (distanceM != null) {
            if (distanceM < 1000) {
                sb.append(" - ").append(distanceM.intValue()).append("米");
            } else {
                sb.append(" - ").append(String.format("%.1f", distanceM / 1000)).append("公里");
            }
        }
        sb.append("\n");
    }
}
