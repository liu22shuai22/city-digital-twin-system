package com.citydt.service.impl;

import com.citydt.config.AiProperties;
import com.citydt.exception.AiNotConfiguredException;
import com.citydt.model.dto.AiChatMessageDto;
import com.citydt.model.dto.AiChatRequestDto;
import com.citydt.model.dto.AiChatResponseDto;
import com.citydt.model.dto.LifeCircleDto;
import com.citydt.model.dto.NearbyFacilityDto;
import com.citydt.model.dto.VitalityAroundDto;
import com.citydt.model.dto.VitalityMapDto;
import com.citydt.service.AiChatService;
import com.citydt.service.AiRateLimiter;
import com.citydt.service.PublicService;
import com.citydt.service.RoadVitalityService;
import com.citydt.service.VitalityService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Service
public class AiChatServiceImpl implements AiChatService {

    private static final Logger log = LoggerFactory.getLogger(AiChatServiceImpl.class);

    private static final String SYSTEM_PROMPT = """
            你是「城市数字孪生」H5 应用里的市民助手，用简体中文、口语化但专业地回答。

            【应用能力】
            · 附近：拖动地图选点，500 米分析圈；展示活力分（绿视率约 30% + 街景活力约 70%）、绿视率、周边设施；可跳转生活圈或在此位置提建议。
            · 生活圈：以查询中心为圆心约 1.17 公里（约 15 分钟步行）；可筛选医院、学校、公园等；点击设施看详情、可设为新的查询中心。
            · 提建议：地图标记位置、逆地理地址、分类（建议/点赞/投诉）、说明与拍照；在「我的」-「我的反馈」看进度。
            · 我的：参与投票（赞同/反对）、查看反馈与账号信息。
            · 无街景数据时：可提示距最近采样距离，并支持「前往最近有数据的区域」；定位钮回到 GPS。

            【回答规则】
            · 只回答用户的最后一个问题，不要重复回答历史问题。
            · 当用户询问应用功能问题时，详细解答并提供操作指引。
            · 当用户询问其他话题时，友好地正常回答，不要拒绝。
            · 回答尽量简洁明了，需要分点时用「·」开头列表，不要输出 Markdown 标题或代码块。
            · 如果用户询问当前位置相关问题（活力、设施等），优先调用工具获取实时数据。
            · 如果工具返回该位置无数据，请友好告知用户，并建议移动地图到有数据的区域。
            """;

    private final AiProperties aiProperties;
    private final AiRateLimiter aiRateLimiter;
    private final VitalityService vitalityService;
    private final RoadVitalityService roadVitalityService;
    private final PublicService publicService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient;

    public AiChatServiceImpl(AiProperties aiProperties, AiRateLimiter aiRateLimiter, VitalityService vitalityService, RoadVitalityService roadVitalityService, PublicService publicService) {
        this.aiProperties = aiProperties;
        this.aiRateLimiter = aiRateLimiter;
        this.vitalityService = vitalityService;
        this.roadVitalityService = roadVitalityService;
        this.publicService = publicService;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    @Override
    public AiChatResponseDto chat(AiChatRequestDto request, Long userId) {
        String apiKey = prepareRequest(userId);
        String primary = aiProperties.getModel();
        String fallback = aiProperties.getFallbackModel();

        try {
            return invokeChat(apiKey, request, primary, false);
        } catch (IllegalArgumentException first) {
            if (fallback == null || fallback.isBlank() || fallback.equals(primary)) {
                throw first;
            }
            log.warn("AI primary model failed ({}), retry with fallback: {} — {}",
                    primary, fallback, first.getMessage());
            try {
                AiChatResponseDto dto = invokeChat(apiKey, request, fallback, false);
                dto.setModel(fallback + " (备用)");
                return dto;
            } catch (IllegalArgumentException second) {
                throw new IllegalArgumentException(
                        "模型服务异常：" + first.getMessage() + "；备用模型也失败：" + second.getMessage());
            }
        }
    }

    @Override
    public SseEmitter streamChat(AiChatRequestDto request, Long userId) {
        if (!aiProperties.isStreamEnabled()) {
            throw new IllegalArgumentException("AI 流式输出已关闭，请使用非流式接口");
        }
        String apiKey = prepareRequest(userId);
        ObjectNode body = buildRequestBody(request, aiProperties.getModel(), true);

        long timeoutMs = aiProperties.getTimeoutSeconds() * 1000L + 5000L;
        SseEmitter emitter = new SseEmitter(timeoutMs);
        String fallback = aiProperties.getFallbackModel();

        CompletableFuture.runAsync(() -> {
            try {
                runStream(apiKey, body, emitter, aiProperties.getModel());
            } catch (Exception e) {
                String msg = e.getMessage() != null ? e.getMessage() : "流式输出失败";
                if (fallback != null && !fallback.isBlank()
                        && !fallback.equals(aiProperties.getModel())
                        && (msg.contains("模型服务异常") || msg.contains("内容为空"))) {
                    log.warn("AI stream primary failed, retry fallback {}", fallback);
                    try {
                        ObjectNode fbBody = buildRequestBody(request, fallback, true);
                        runStream(apiKey, fbBody, emitter, fallback);
                        return;
                    } catch (Exception e2) {
                        msg = e2.getMessage() != null ? e2.getMessage() : msg;
                    }
                }
                sendStreamError(emitter, msg);
            }
        });

        emitter.onTimeout(emitter::complete);
        emitter.onError(ex -> emitter.complete());
        return emitter;
    }

    private AiChatResponseDto invokeChat(String apiKey, AiChatRequestDto request, String model, boolean stream) {
        try {
            ObjectNode body = buildRequestBody(request, model, stream);
            HttpResponse<String> response = sendJsonRequest(apiKey, body);
            if (response.statusCode() != 200) {
                String detail = extractErrorMessage(response.body());
                log.warn("SiliconFlow HTTP {} model={} body={}", response.statusCode(), model,
                        truncate(response.body(), 500));
                if (response.statusCode() == 401) {
                    throw new AiNotConfiguredException(formatUpstreamError(response.statusCode(), detail));
                }
                throw new IllegalArgumentException(formatUpstreamError(response.statusCode(), detail));
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode choice = root.path("choices").path(0);
            JsonNode message = choice.path("message");

            // 处理 Tool Calls
            if (message.has("tool_calls")) {
                return handleToolCalls(apiKey, request, model, message.get("tool_calls"));
            }

            String text = extractMessageText(message);
            if (text.isBlank()) {
                log.warn("SiliconFlow empty content model={} body={}", model, truncate(response.body(), 500));
                throw new IllegalArgumentException("模型返回内容为空，请检查 app.ai.model 是否在硅基流动可用");
            }

            AiChatResponseDto dto = new AiChatResponseDto();
            dto.setContent(text);
            dto.setModel(root.path("model").asText(model));
            return dto;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("调用 AI 失败：" + e.getMessage());
        }
    }

    private void runStream(String apiKey, ObjectNode body, SseEmitter emitter, String modelLabel) throws Exception {
        String url = trimTrailingSlash(aiProperties.getBaseUrl()) + "/chat/completions";
        
        // 1. 发送"思考中"事件
        log.info("AI chain: step 1 - 开始思考");
        emitter.send(SseEmitter.event().data(toChainStepJson(1, "思考中", "正在理解你的问题...", "thinking")));
        
        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(aiProperties.getTimeoutSeconds()))
                .header("Authorization", "Bearer " + apiKey.trim())
                .header("Content-Type", "application/json")
                .header("Accept", "text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                .build();

        log.info("AI stream request started: model={}, url={}", modelLabel, url);

        HttpResponse<java.io.InputStream> response = httpClient.send(
                httpRequest, HttpResponse.BodyHandlers.ofInputStream());

        if (response.statusCode() != 200) {
            String errBody = new String(response.body().readAllBytes(), StandardCharsets.UTF_8);
            response.body().close();
            log.warn("SiliconFlow stream HTTP {} model={} body={}", response.statusCode(), modelLabel,
                    truncate(errBody, 500));
            if (response.statusCode() == 401) {
                throw new AiNotConfiguredException(formatUpstreamError(response.statusCode(), extractErrorMessage(errBody)));
            }
            throw new IllegalArgumentException(formatUpstreamError(response.statusCode(), extractErrorMessage(errBody)));
        }

        log.info("AI stream response received: HTTP 200");

        String model = aiProperties.getModel();
        StringBuilder full = new StringBuilder();
        int lineCount = 0;
        int chunkCount = 0;
        boolean firstChunkReceived = false;
        boolean thinkingStepUpdated = false;
        long startTime = System.currentTimeMillis();
        long firstChunkTimeoutMs = 15000; // 首次数据超时：15秒
        long heartbeatIntervalMs = 10000; // 心跳间隔：10秒
        long lastHeartbeatTime = startTime;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lineCount++;
                
                // 检查首次数据超时
                if (!firstChunkReceived && System.currentTimeMillis() - startTime > firstChunkTimeoutMs) {
                    log.error("AI stream first chunk timeout: {}ms elapsed, lines={}", 
                            System.currentTimeMillis() - startTime, lineCount);
                    throw new IllegalArgumentException("模型响应超时，请稍后重试");
                }
                
                // 发送心跳保持连接
                if (System.currentTimeMillis() - lastHeartbeatTime > heartbeatIntervalMs) {
                    try {
                        emitter.send(SseEmitter.event().data(toStreamJson("heartbeat", null, null)));
                    } catch (Exception e) {
                        log.warn("Failed to send heartbeat: {}", e.getMessage());
                    }
                    lastHeartbeatTime = System.currentTimeMillis();
                }
                
                if (!line.startsWith("data:")) {
                    continue;
                }
                String payload = line.substring(5).trim();
                if (payload.isEmpty() || "[DONE]".equals(payload)) {
                    if ("[DONE]".equals(payload)) {
                        log.info("AI stream received [DONE], lines={}, chunks={}, contentLength={}", 
                                lineCount, chunkCount, full.length());
                        break;
                    }
                    continue;
                }
                try {
                    JsonNode root = objectMapper.readTree(payload);
                    if (root.has("model") && root.get("model").isTextual()) {
                        model = root.get("model").asText(model);
                    }
                    JsonNode delta = root.path("choices").path(0).path("delta");
                    String content = delta.path("content").asText("");
                    String reasoning = delta.path("reasoning_content").asText("");
                    String piece;
                    String type;
                    if (!content.isEmpty()) {
                        piece = content;
                        type = "answer";
                    } else if (!reasoning.isEmpty()) {
                        piece = reasoning.replaceAll("[()（）]", "");
                        type = "reasoning";
                    } else {
                        log.debug("AI stream empty delta at line {}", lineCount);
                        continue;
                    }
                    
                    // 第一个数据块到达时，更新思考步骤为完成
                    if (!firstChunkReceived && !thinkingStepUpdated) {
                        log.info("AI chain: step 1 - 思考完成");
                        emitter.send(SseEmitter.event().data(toChainStepJson(1, "思考中", "已理解问题，正在生成回答...", "done")));
                        thinkingStepUpdated = true;
                    }
                    
                    firstChunkReceived = true;
                    chunkCount++;
                    full.append(piece);
                    emitter.send(SseEmitter.event().data(toStreamJson(type, piece, null)));
                } catch (Exception e) {
                    log.warn("AI stream parse error at line {}: {}", lineCount, e.getMessage());
                }
            }
        }

        if (full.length() == 0) {
            log.error("AI stream returned empty content, model={}, lines={}, chunks={}", 
                    modelLabel, lineCount, chunkCount);
            throw new IllegalArgumentException("模型返回内容为空，可尝试在配置中更换 app.ai.model");
        }

        log.info("AI stream completed: model={}, contentLength={}", model, full.length());
        emitter.send(SseEmitter.event().data(toStreamJson("done", null, model)));
        emitter.complete();
    }
    
    private String toChainStepJson(int step, String title, String desc, String status) throws Exception {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", "chain_step");
        map.put("step", step);
        map.put("title", title);
        map.put("description", desc);
        map.put("status", status); // "thinking", "done", "tool_call", "error"
        return objectMapper.writeValueAsString(map);
    }

    private void sendStreamError(SseEmitter emitter, String message) {
        try {
            emitter.send(SseEmitter.event().data(toStreamJson("error", message, null)));
            emitter.complete();
        } catch (Exception ignored) {
            emitter.completeWithError(new IllegalArgumentException(message));
        }
    }

    private String toStreamJson(String type, String text, String model) throws Exception {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", type);
        if ("error".equals(type)) {
            map.put("message", text != null ? text : "未知错误");
        } else if (text != null) {
            map.put("content", text);
        }
        if (model != null) {
            map.put("model", model);
        }
        return objectMapper.writeValueAsString(map);
    }

    private String prepareRequest(Long userId) {
        if (!aiProperties.isEnabled()) {
            throw new AiNotConfiguredException("AI 助手已关闭，请联系管理员开启 app.ai.enabled");
        }
        String apiKey = aiProperties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new AiNotConfiguredException(
                    "AI 服务未配置：请在服务端设置环境变量 SILICONFLOW_API_KEY 后重启后端");
        }
        aiRateLimiter.checkAndConsume(userId);
        return apiKey;
    }

    private void ensureHasUserMessage(List<AiChatMessageDto> history) {
        boolean hasUser = false;
        for (AiChatMessageDto m : history) {
            if (m == null || m.getRole() == null) {
                continue;
            }
            if ("user".equalsIgnoreCase(m.getRole().trim()) && !sanitize(m.getContent()).isEmpty()) {
                hasUser = true;
                break;
            }
        }
        if (!hasUser) {
            throw new IllegalArgumentException("messages 中需至少包含一条有效的用户消息");
        }
    }

    private ObjectNode buildRequestBody(AiChatRequestDto request, String model, boolean stream) {
        List<AiChatMessageDto> history = trimHistory(request.getMessages());
        ensureHasUserMessage(history);
        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", model);
        body.put("max_tokens", aiProperties.getMaxTokens());
        body.put("temperature", aiProperties.getTemperature());
        body.put("stream", stream);
        
        // DeepSeek-V4-Flash 模型需要此参数启用思考链模式
        if (model != null && model.contains("DeepSeek-V4-Flash")) {
            body.put("reasoning_type", "deepseek_reasoning");
        }

        addTools(body);

        ArrayNode messages = body.putArray("messages");
        
        // 使用自定义系统提示词，若无则使用默认值
        String systemContent = request.getSystemPrompt();
        if (systemContent == null || systemContent.isBlank()) {
            systemContent = buildSystemPrompt(request.getRoutePath(), request.getCurrentLocation());
        }
        messages.addObject()
                .put("role", "system")
                .put("content", systemContent);
        
        // 插入当前时间上下文
        messages.addObject()
                .put("role", "system")
                .put("content", "当前北京时间：" + java.time.LocalDateTime.now());
                
        for (AiChatMessageDto msg : history) {
            String content = sanitize(msg.getContent());
            if (content.isEmpty()) {
                continue;
            }
            messages.addObject()
                    .put("role", msg.getRole())
                    .put("content", content);
        }
        return body;
    }

    private AiChatResponseDto handleToolCalls(String apiKey, AiChatRequestDto request, String model, JsonNode toolCalls) throws Exception {
        List<AiChatMessageDto> messages = new ArrayList<>(request.getMessages());
        
        // 1. 添加助手发出的 tool_calls 消息（必须）
        ObjectNode assistantMsg = objectMapper.createObjectNode();
        assistantMsg.put("role", "assistant");
        assistantMsg.set("tool_calls", toolCalls);
        
        for (JsonNode call : toolCalls) {
            String funcName = call.path("function").path("name").asText();
            JsonNode args = objectMapper.readTree(call.path("function").path("arguments").asText());
            String callId = call.path("id").asText();
            
            String result = executeTool(funcName, args, request.getCurrentLocation());
            
            // 将工具执行结果加入上下文
            AiChatMessageDto toolMsg = new AiChatMessageDto();
            toolMsg.setRole("tool");
            toolMsg.setContent(result);
            messages.add(toolMsg);
        }
        
        // 发起第二次请求（携带工具结果）
        AiChatRequestDto secondRequest = new AiChatRequestDto();
        secondRequest.setMessages(messages);
        secondRequest.setSystemPrompt(request.getSystemPrompt());
        secondRequest.setRoutePath(request.getRoutePath());
        secondRequest.setCurrentLocation(request.getCurrentLocation());
        
        return invokeChat(apiKey, secondRequest, model, false);
    }

    private String executeTool(String funcName, JsonNode args, AiChatRequestDto.LocationDto currentLocation) {
        try {
            switch (funcName) {
                case "get_current_vitality":
                    return getCurrentVitality(args, currentLocation);
                case "get_nearby_facilities":
                    return getNearbyFacilities(args, currentLocation);
                case "get_city_vitality":
                    return getCityVitality(args);
                default:
                    return "未知工具: " + funcName;
            }
        } catch (Exception e) {
            log.error("工具执行失败: {} - {}", funcName, e.getMessage(), e);
            return "工具执行失败: " + e.getMessage();
        }
    }

    private String getCurrentVitality(JsonNode args, AiChatRequestDto.LocationDto location) {
        Double lng = args.has("lng") ? args.path("lng").asDouble() : (location != null ? location.getLng() : null);
        Double lat = args.has("lat") ? args.path("lat").asDouble() : (location != null ? location.getLat() : null);
        
        if (lng == null || lat == null) {
            return "无法获取活力数据：缺少位置信息";
        }
        
        try {
            VitalityAroundDto vitalityData = roadVitalityService.getRoadVitalityAround(lng, lat, 500.0);
            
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

    private String getNearbyFacilities(JsonNode args, AiChatRequestDto.LocationDto location) {
        Double lng = args.has("lng") ? args.path("lng").asDouble() : (location != null ? location.getLng() : null);
        Double lat = args.has("lat") ? args.path("lat").asDouble() : (location != null ? location.getLat() : null);
        String type = args.has("type") ? args.path("type").asText(null) : null;
        int limit = args.has("limit") ? args.path("limit").asInt(5) : 5;

        if (lng == null || lat == null) {
            return "无法获取设施数据：缺少位置信息";
        }

        try {
            LifeCircleDto lifeCircleData = publicService.getLifeCircleAround(lng, lat, type);
            if (lifeCircleData == null || lifeCircleData.getFacilities() == null || lifeCircleData.getFacilities().isEmpty()) {
                return "当前位置附近暂无设施数据";
            }

            List<NearbyFacilityDto> facilities = lifeCircleData.getFacilities();
            StringBuilder sb = new StringBuilder();
            sb.append("【附近设施】\n");

            int count = 0;
            for (NearbyFacilityDto facility : facilities) {
                if (count >= limit) break;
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

    private String getCityVitality(JsonNode args) {
        double minLng = args.path("minLng").asDouble();
        double minLat = args.path("minLat").asDouble();
        double maxLng = args.path("maxLng").asDouble();
        double maxLat = args.path("maxLat").asDouble();
        List<VitalityMapDto> data = vitalityService.getVitalityMapData(minLng, minLat, maxLng, maxLat);
        double avgVitality = data.stream().mapToDouble(VitalityMapDto::getVitalityScore).average().orElse(0.0);
        double avgGreen = data.stream().mapToDouble(VitalityMapDto::getGreenRatio).average().orElse(0.0);
        return String.format("区域平均活力分: %.2f, 平均绿视率: %.2f%%, 包含采样点: %d", 
                avgVitality, avgGreen * 100, data.size());
    }

    private void addTools(ObjectNode body) {
        // 如果是流式输出，暂时关闭工具调用（简化逻辑）
        if (body.path("stream").asBoolean()) {
            return;
        }
        
        ArrayNode tools = body.putArray("tools");
        
        // 工具1：获取当前位置活力分
        ObjectNode getCurrentVitality = tools.addObject();
        getCurrentVitality.put("type", "function");
        ObjectNode func1 = getCurrentVitality.putObject("function");
        func1.put("name", "get_current_vitality");
        func1.put("description", "获取用户当前位置或指定位置的活力分、绿视率等数据。如果用户询问「这里活力怎么样」、「活力分多少」等问题，调用此工具。");
        ObjectNode params1 = func1.putObject("parameters");
        params1.put("type", "object");
        ObjectNode p1 = params1.putObject("properties");
        p1.putObject("lng").put("type", "number").put("description", "经度（可选，如果不传使用用户当前位置）");
        p1.putObject("lat").put("type", "number").put("description", "纬度（可选，如果不传使用用户当前位置）");
        
        // 工具2：获取附近设施
        ObjectNode getNearbyFacilities = tools.addObject();
        getNearbyFacilities.put("type", "function");
        ObjectNode func2 = getNearbyFacilities.putObject("function");
        func2.put("name", "get_nearby_facilities");
        func2.put("description", "获取用户当前位置或指定位置附近的设施列表（医院、学校、公园等）。如果用户询问「附近有公园吗」、「周围有什么设施」等问题，调用此工具。");
        ObjectNode params2 = func2.putObject("parameters");
        params2.put("type", "object");
        ObjectNode p2 = params2.putObject("properties");
        p2.putObject("lng").put("type", "number").put("description", "经度（可选）");
        p2.putObject("lat").put("type", "number").put("description", "纬度（可选）");
        p2.putObject("type").put("type", "string").put("description", "设施类型筛选（可选）：医院、学校、公园、超市等");
        p2.putObject("limit").put("type", "integer").put("description", "返回数量限制，默认5个");
        
        // 工具3：获取区域平均活力（保留原有）
        ObjectNode getVitality = tools.addObject();
        getVitality.put("type", "function");
        ObjectNode func3 = getVitality.putObject("function");
        func3.put("name", "get_city_vitality");
        func3.put("description", "获取指定区域的平均城市活力分、绿视率和设施密度。坐标范围通过 bbox 传入。");
        ObjectNode params3 = func3.putObject("parameters");
        params3.put("type", "object");
        ObjectNode p3 = params3.putObject("properties");
        p3.putObject("minLng").put("type", "number");
        p3.putObject("minLat").put("type", "number");
        p3.putObject("maxLng").put("type", "number");
        p3.putObject("maxLat").put("type", "number");
        ArrayNode req3 = params3.putArray("required");
        req3.add("minLng").add("minLat").add("maxLng").add("maxLat");

        body.put("tool_choice", "auto");
    }

    private HttpResponse<String> sendJsonRequest(String apiKey, ObjectNode body) throws Exception {
        String url = trimTrailingSlash(aiProperties.getBaseUrl()) + "/chat/completions";
        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(aiProperties.getTimeoutSeconds()))
                .header("Authorization", "Bearer " + apiKey.trim())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                .build();
        return httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
    }

    private List<AiChatMessageDto> trimHistory(List<AiChatMessageDto> input) {
        List<AiChatMessageDto> list = new ArrayList<>();
        for (AiChatMessageDto m : input) {
            if (m == null || m.getRole() == null || m.getContent() == null) {
                continue;
            }
            String role = m.getRole().trim().toLowerCase();
            if (!"user".equals(role) && !"assistant".equals(role)) {
                continue;
            }
            AiChatMessageDto copy = new AiChatMessageDto();
            copy.setRole(role);
            copy.setContent(m.getContent());
            list.add(copy);
        }
        int max = Math.max(2, aiProperties.getMaxHistoryMessages());
        if (list.size() > max) {
            return list.subList(list.size() - max, list.size());
        }
        return list;
    }

    private String buildSystemPrompt(String routePath, AiChatRequestDto.LocationDto location) {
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
            sb.append("\n用户可能会询问关于当前位置的问题，请使用工具获取实时数据回答。");
        }
        
        return sb.toString();
    }

    /** 合并 content 与 reasoning_content（思考链模型） */
    private static String extractMessageText(JsonNode message) {
        if (message == null || message.isMissingNode()) {
            return "";
        }
        String content = message.path("content").asText("");
        if (!content.isBlank()) {
            return content.trim();
        }
        return message.path("reasoning_content").asText("").trim();
    }

    private String sanitize(String text) {
        if (text == null) {
            return "";
        }
        String t = text.trim();
        if (t.length() > 2000) {
            return t.substring(0, 2000);
        }
        return t;
    }

    private String formatUpstreamError(int status, String detail) {
        String base = "上游返回 HTTP " + status;
        if (detail == null || detail.isBlank()) {
            if (status == 401) {
                return base + "：API Key 无效或未授权，请检查 SILICONFLOW_API_KEY";
            }
            if (status == 403) {
                return base + "：无权限，请确认账户余额与模型权限";
            }
            if (status == 429) {
                return base + "：请求过于频繁或额度不足";
            }
            return base;
        }
        return base + "：" + detail;
    }

    private String extractErrorMessage(String body) {
        if (body == null || body.isBlank()) {
            return "";
        }
        try {
            JsonNode root = objectMapper.readTree(body);
            StringBuilder sb = new StringBuilder();
            if (root.has("code")) {
                sb.append("code=").append(root.get("code").asText()).append(" ");
            }
            if (root.has("message") && root.get("message").isTextual()) {
                sb.append(root.get("message").asText());
            }
            if (root.path("error").isTextual()) {
                if (sb.length() > 0) sb.append(" ");
                sb.append(root.get("error").asText());
            }
            if (root.path("error").isObject()) {
                JsonNode err = root.get("error");
                if (err.has("message")) {
                    if (sb.length() > 0) sb.append(" ");
                    sb.append(err.get("message").asText());
                }
                if (err.has("code")) {
                    if (sb.length() > 0) sb.append(" ");
                    sb.append("code=").append(err.get("code").asText());
                }
            }
            return sb.toString().trim();
        } catch (Exception ignored) {
            return truncate(body, 200);
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }

    private String trimTrailingSlash(String url) {
        if (url == null || url.isEmpty()) {
            return "https://api.siliconflow.cn/v1";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
