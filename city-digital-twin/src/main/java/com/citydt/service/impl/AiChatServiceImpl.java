package com.citydt.service.impl;

import com.citydt.config.AiProperties;
import com.citydt.exception.AiNotConfiguredException;
import com.citydt.model.dto.AiChatMessageDto;
import com.citydt.model.dto.AiChatRequestDto;
import com.citydt.model.dto.AiChatResponseDto;
import com.citydt.service.AiChatService;
import com.citydt.service.AiRateLimiter;
import com.citydt.service.ai.AgentMemoryStore;
import com.citydt.service.ai.AgentSessionStore;
import com.citydt.service.ai.AiSystemPromptBuilder;
import com.citydt.service.ai.CitizenAssistant;
import com.citydt.service.ai.CitizenAssistantFactory;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 市民 AI 对话 Facade：限流 + LangChain4j Agent + 兼容现有 H5 SSE 协议。
 */
@Service
public class AiChatServiceImpl implements AiChatService {

    private static final Logger log = LoggerFactory.getLogger(AiChatServiceImpl.class);

    private final AiProperties aiProperties;
    private final AiRateLimiter aiRateLimiter;
    private final AiSystemPromptBuilder systemPromptBuilder;
    private final CitizenAssistantFactory assistantFactory;
    private final AgentMemoryStore memoryStore;
    private final AgentSessionStore sessionStore;
    private final ObjectMapper objectMapper;

    public AiChatServiceImpl(
            AiProperties aiProperties,
            AiRateLimiter aiRateLimiter,
            AiSystemPromptBuilder systemPromptBuilder,
            CitizenAssistantFactory assistantFactory,
            AgentMemoryStore memoryStore,
            AgentSessionStore sessionStore,
            ObjectMapper objectMapper) {
        this.aiProperties = aiProperties;
        this.aiRateLimiter = aiRateLimiter;
        this.systemPromptBuilder = systemPromptBuilder;
        this.assistantFactory = assistantFactory;
        this.memoryStore = memoryStore;
        this.sessionStore = sessionStore;
        this.objectMapper = objectMapper;
    }

    @Override
    public AiChatResponseDto chat(AiChatRequestDto request, Long userId, String clientIp, boolean authenticated) {
        prepareRequest(userId, clientIp, authenticated);
        boolean allowCustomSystem = isInternalCaller(clientIp);
        String primary = aiProperties.getModel();
        String fallback = aiProperties.getFallbackModel();

        try {
            return invokeChat(request, primary, allowCustomSystem, userId);
        } catch (RuntimeException first) {
            if (fallback == null || fallback.isBlank() || fallback.equals(primary)) {
                throw wrapModelError(first);
            }
            log.warn("AI primary model failed ({}), retry with fallback: {} — {}",
                    primary, fallback, first.getMessage());
            try {
                AiChatResponseDto dto = invokeChat(request, fallback, allowCustomSystem, userId);
                dto.setModel(fallback + " (备用)");
                return dto;
            } catch (RuntimeException second) {
                throw new IllegalArgumentException(
                        "模型服务异常：" + rootMessage(first) + "；备用模型也失败：" + rootMessage(second));
            }
        }
    }

    @Override
    public SseEmitter streamChat(AiChatRequestDto request, Long userId, String clientIp, boolean authenticated) {
        if (!aiProperties.isStreamEnabled()) {
            throw new IllegalArgumentException("AI 流式输出已关闭，请使用非流式接口");
        }
        prepareRequest(userId, clientIp, authenticated);

        long timeoutMs = aiProperties.getTimeoutSeconds() * 1000L + 15_000L;
        SseEmitter emitter = new SseEmitter(timeoutMs);
        String primary = aiProperties.getModel();
        String fallback = aiProperties.getFallbackModel();

        CompletableFuture.runAsync(() -> {
            AtomicBoolean progressed = new AtomicBoolean(false);
            try {
                runAgentStream(request, emitter, primary, progressed, userId);
            } catch (Exception e) {
                String msg = rootMessage(e);
                // 已推过工具/回答时不再整段换模型重跑，避免 SSE 半截内容错乱
                if (!progressed.get()
                        && fallback != null && !fallback.isBlank()
                        && !fallback.equals(primary)
                        && shouldRetryFallback(msg)) {
                    log.warn("AI agent primary failed, retry fallback {}", fallback);
                    try {
                        runAgentStream(request, emitter, fallback, new AtomicBoolean(false), userId);
                        return;
                    } catch (Exception e2) {
                        msg = rootMessage(e2);
                    }
                }
                sendStreamError(emitter, msg);
            }
        });

        emitter.onTimeout(emitter::complete);
        emitter.onError(ex -> emitter.complete());
        return emitter;
    }

    private AiChatResponseDto invokeChat(
            AiChatRequestDto request, String model, boolean allowCustomSystem, Long userId) {
        if (allowCustomSystem && request.getSystemPrompt() != null && !request.getSystemPrompt().isBlank()) {
            return invokePlainChat(request, model);
        }
        return invokeAgentChat(request, model, userId);
    }

    /** 管理端拟稿等：无工具，自定义 system */
    private AiChatResponseDto invokePlainChat(AiChatRequestDto request, String model) {
        List<AiChatMessageDto> history = trimHistory(request.getMessages());
        ensureHasUserMessage(history);
        String lastUser = lastUserContent(history);

        ChatModel chatModel = assistantFactory.chatModel(model);
        ChatResponse response = chatModel.chat(
                SystemMessage.from(request.getSystemPrompt().trim()),
                UserMessage.from(lastUser));

        String text = response.aiMessage() != null ? response.aiMessage().text() : null;
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("模型返回内容为空，请检查 app.ai.model 是否在硅基流动可用");
        }
        AiChatResponseDto dto = new AiChatResponseDto();
        dto.setContent(text.trim());
        dto.setModel(response.modelName() != null ? response.modelName() : model);
        return dto;
    }

    private AiChatResponseDto invokeAgentChat(AiChatRequestDto request, String model, Long userId) {
        String memoryId = UUID.randomUUID().toString();
        sessionStore.begin(memoryId, request.getCurrentLocation(), userId);
        try {
            String lastUser = seedMemory(memoryId, request);
            CitizenAssistant assistant = assistantFactory.assistant(model);
            String answer = assistant.chat(memoryId, lastUser);
            if (answer == null || answer.isBlank()) {
                throw new IllegalArgumentException("模型返回内容为空，可尝试在配置中更换 app.ai.model");
            }
            AiChatResponseDto dto = new AiChatResponseDto();
            dto.setContent(answer.trim());
            dto.setModel(model);
            return dto;
        } finally {
            memoryStore.remove(memoryId);
            sessionStore.end(memoryId);
        }
    }

    private void runAgentStream(
            AiChatRequestDto request,
            SseEmitter emitter,
            String model,
            AtomicBoolean progressed,
            Long userId) throws Exception {
        String memoryId = UUID.randomUUID().toString();
        sessionStore.begin(memoryId, request.getCurrentLocation(), userId);
        AtomicInteger uiStep = new AtomicInteger(0);
        AtomicBoolean understood = new AtomicBoolean(false);
        AtomicBoolean thinkingStarted = new AtomicBoolean(false);
        AtomicBoolean thinkingMarkedDone = new AtomicBoolean(false);
        AtomicBoolean answerEmitted = new AtomicBoolean(false);
        AtomicReference<String> modelUsed = new AtomicReference<>(model);
        AtomicReference<Throwable> errorRef = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);

        try {
            sendSafe(emitter, toChainStepJson(uiStep.incrementAndGet(), "理解意图", "正在分析你要办的事…", "thinking"));

            String lastUser = seedMemory(memoryId, request);
            CitizenAssistant assistant = assistantFactory.assistant(model);

            assistant.chatStream(memoryId, lastUser)
                    .beforeToolExecution(before -> {
                        if (!understood.getAndSet(true)) {
                            sendSafe(emitter, toChainStepJson(uiStep.get(), "理解完成", "已识别任务，开始调用工具", "done"));
                        }
                        String funcName = before.request() != null ? before.request().name() : "tool";
                        sendSafe(emitter, toChainStepJson(
                                uiStep.incrementAndGet(),
                                toolTitle(funcName),
                                "正在执行 " + funcName,
                                "tool_call"));
                    })
                    .onToolExecuted(execution -> {
                        progressed.set(true);
                        String funcName = execution.request() != null ? execution.request().name() : "tool";
                        String result = execution.result();
                        emitClientActionIfPresent(emitter, result);
                        sendSafe(emitter, toChainStepJson(
                                uiStep.get(),
                                toolTitle(funcName),
                                summarizeToolResult(funcName, result),
                                "done"));
                    })
                    .onPartialThinking(thinking -> {
                        if (thinking != null && thinking.text() != null && !thinking.text().isBlank()) {
                            if (!thinkingStarted.getAndSet(true)) {
                                if (!understood.getAndSet(true)) {
                                    sendSafe(emitter, toChainStepJson(
                                            uiStep.get(), "理解完成", "开始深度思考", "done"));
                                }
                                sendSafe(emitter, toChainStepJson(
                                        uiStep.incrementAndGet(), "深度思考", "正在推理…", "thinking"));
                            }
                            progressed.set(true);
                            sendSafe(emitter, toStreamJson("reasoning", thinking.text(), null));
                        }
                    })
                    .onPartialResponse(token -> {
                        if (token != null && !token.isEmpty()) {
                            if (thinkingStarted.get() && thinkingMarkedDone.compareAndSet(false, true)) {
                                sendSafe(emitter, toChainStepJson(
                                        uiStep.get(), "深度思考", "思考完成", "done"));
                            }
                            if (!understood.getAndSet(true)) {
                                sendSafe(emitter, toChainStepJson(
                                        uiStep.get(),
                                        "理解完成",
                                        thinkingStarted.get() ? "思考完成，生成回复" : "直接回答",
                                        "done"));
                            }
                            answerEmitted.set(true);
                            progressed.set(true);
                            sendSafe(emitter, toStreamJson("answer", token, null));
                        }
                    })
                    .onCompleteResponse(response -> {
                        if (response != null && response.modelName() != null) {
                            modelUsed.set(response.modelName());
                        }
                        if (response != null && response.aiMessage() != null) {
                            var aiMsg = response.aiMessage();
                            // 部分网关只在最终包带回 thinking，补推到前端
                            String thinkingText = aiMsg.thinking();
                            if (thinkingText != null && !thinkingText.isBlank() && !thinkingStarted.get()) {
                                thinkingStarted.set(true);
                                if (!understood.getAndSet(true)) {
                                    sendSafe(emitter, toChainStepJson(
                                            uiStep.get(), "理解完成", "深度思考", "done"));
                                }
                                sendSafe(emitter, toChainStepJson(
                                        uiStep.incrementAndGet(), "深度思考", "思考完成", "done"));
                                chunkReasoning(emitter, thinkingText);
                                progressed.set(true);
                            }
                            String text = aiMsg.text();
                            // 硅基/DeepSeek 在 tool 轮后常不吐 partial：只要还没推过 answer，就补发全文
                            if (text != null && !text.isBlank() && !answerEmitted.get()) {
                                if (!understood.getAndSet(true)) {
                                    sendSafe(emitter, toChainStepJson(
                                            uiStep.get(),
                                            "理解完成",
                                            thinkingStarted.get() ? "思考完成，生成回复" : "直接回答",
                                            "done"));
                                }
                                sendSafe(emitter, toChainStepJson(
                                        uiStep.incrementAndGet(), "生成回复", "正在整理给你的说明…", "done"));
                                chunkAnswer(emitter, text);
                                answerEmitted.set(true);
                                progressed.set(true);
                            }
                        }
                        sendSafe(emitter, toStreamJson("done", null, modelUsed.get()));
                        completeSafe(emitter);
                        done.countDown();
                    })
                    .onError(err -> {
                        errorRef.set(err);
                        done.countDown();
                    })
                    .start();

            boolean finished = done.await(aiProperties.getTimeoutSeconds() + 15L, TimeUnit.SECONDS);
            if (!finished) {
                throw new IllegalArgumentException("查询耗时较长，请稍后重试或换个更简短的问题");
            }
            if (errorRef.get() != null) {
                throw wrapModelError(errorRef.get());
            }
        } finally {
            memoryStore.remove(memoryId);
            sessionStore.end(memoryId);
        }
    }

    /** 写入 system + 历史（不含最后一条 user），返回最后一条用户内容 */
    private String seedMemory(String memoryId, AiChatRequestDto request) {
        List<AiChatMessageDto> history = trimHistory(request.getMessages());
        ensureHasUserMessage(history);

        int maxMessages = Math.max(4, aiProperties.getMaxHistoryMessages() + 4);
        ChatMemory memory = memoryStore.getOrCreate(memoryId, maxMessages);
        memory.clear();

        String systemContent = systemPromptBuilder.build(request.getRoutePath(), request.getCurrentLocation());
        memory.add(SystemMessage.from(systemContent));
        memory.add(SystemMessage.from("当前北京时间：" + java.time.LocalDateTime.now()));

        int lastUserIndex = indexOfLastUser(history);
        String lastUser = sanitize(history.get(lastUserIndex).getContent());
        if (lastUser.isEmpty()) {
            throw new IllegalArgumentException("messages 中需至少包含一条有效的用户消息");
        }

        for (int i = 0; i < history.size(); i++) {
            if (i == lastUserIndex) {
                continue; // 本轮 user 由 AiServices 再写入，避免重复
            }
            AiChatMessageDto msg = history.get(i);
            String content = sanitize(msg.getContent());
            if (content.isEmpty()) {
                continue;
            }
            if ("user".equalsIgnoreCase(msg.getRole())) {
                memory.add(UserMessage.from(content));
            } else {
                memory.add(AiMessage.from(content));
            }
        }
        return lastUser;
    }

    private static int indexOfLastUser(List<AiChatMessageDto> history) {
        for (int i = history.size() - 1; i >= 0; i--) {
            AiChatMessageDto m = history.get(i);
            if (m != null && "user".equalsIgnoreCase(m.getRole()) && m.getContent() != null
                    && !m.getContent().trim().isEmpty()) {
                return i;
            }
        }
        throw new IllegalArgumentException("messages 中需至少包含一条有效的用户消息");
    }

    private static String lastUserContent(List<AiChatMessageDto> history) {
        for (int i = history.size() - 1; i >= 0; i--) {
            AiChatMessageDto m = history.get(i);
            if (m != null && "user".equalsIgnoreCase(m.getRole()) && m.getContent() != null) {
                String c = m.getContent().trim();
                if (!c.isEmpty()) {
                    return c.length() > 2000 ? c.substring(0, 2000) : c;
                }
            }
        }
        throw new IllegalArgumentException("messages 中需至少包含一条有效的用户消息");
    }

    private void chunkAnswer(SseEmitter emitter, String finalText) {
        int chunk = 28;
        for (int i = 0; i < finalText.length(); i += chunk) {
            String piece = finalText.substring(i, Math.min(i + chunk, finalText.length()));
            sendSafe(emitter, toStreamJson("answer", piece, null));
        }
    }

    private void chunkReasoning(SseEmitter emitter, String thinkingText) {
        int chunk = 48;
        for (int i = 0; i < thinkingText.length(); i += chunk) {
            String piece = thinkingText.substring(i, Math.min(i + chunk, thinkingText.length()));
            sendSafe(emitter, toStreamJson("reasoning", piece, null));
        }
    }

    private void emitClientActionIfPresent(SseEmitter emitter, String toolResult) {
        try {
            JsonNode node = objectMapper.readTree(toolResult);
            JsonNode action = node.path("client_action");
            if (!action.isObject()) {
                return;
            }
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("type", "action");
            map.put("name", action.path("name").asText("navigate"));
            if (action.has("path") && action.get("path").isTextual()) {
                map.put("path", action.get("path").asText());
            }
            if (action.has("confirmType") && action.get("confirmType").isTextual()) {
                map.put("confirmType", action.get("confirmType").asText());
            }
            if (action.has("title") && action.get("title").isTextual()) {
                map.put("title", action.get("title").asText());
            }
            if (action.has("summary") && action.get("summary").isTextual()) {
                map.put("summary", action.get("summary").asText());
            }
            if (action.has("query") && action.get("query").isObject()) {
                @SuppressWarnings("unchecked")
                Map<String, Object> query = objectMapper.convertValue(action.get("query"), Map.class);
                map.put("query", query);
            }
            if (action.has("payload") && action.get("payload").isObject()) {
                @SuppressWarnings("unchecked")
                Map<String, Object> payload = objectMapper.convertValue(action.get("payload"), Map.class);
                map.put("payload", payload);
            }
            if (action.has("lng") && action.get("lng").isNumber()) {
                map.put("lng", action.get("lng").asDouble());
            }
            if (action.has("lat") && action.get("lat").isNumber()) {
                map.put("lat", action.get("lat").asDouble());
            }
            sendSafe(emitter, objectMapper.writeValueAsString(map));
        } catch (Exception ignored) {
            // 非 JSON 工具结果，忽略
        }
    }

    private static String toolTitle(String funcName) {
        return switch (funcName == null ? "" : funcName) {
            case "get_current_vitality" -> "查询活力数据";
            case "get_nearby_facilities" -> "查询附近设施";
            case "get_city_vitality" -> "查询区域活力";
            case "list_scenarios" -> "列出改造方案";
            case "navigate_app" -> "打开应用页面";
            case "open_feedback" -> "打开提建议";
            case "open_life_circle" -> "打开生活圈";
            case "set_map_location" -> "定位地图";
            case "propose_feedback" -> "拟反馈草稿";
            case "propose_vote" -> "拟投票确认";
            case "propose_street_photo" -> "准备街拍";
            case "search_system_knowledge" -> "检索系统说明";
            default -> "调用工具";
        };
    }

    private static String summarizeToolResult(String funcName, String result) {
        if (result == null || result.isBlank()) {
            return "已完成";
        }
        if (result.contains("\"confirm\"")) {
            return "已生成待确认卡片";
        }
        if (result.contains("client_action")) {
            return "已向客户端下发操作";
        }
        String oneLine = result.replace('\n', ' ').trim();
        return oneLine.length() > 48 ? oneLine.substring(0, 48) + "…" : oneLine;
    }

    private String prepareRequest(Long userId, String clientIp, boolean authenticated) {
        if (!aiProperties.isEnabled()) {
            throw new AiNotConfiguredException("AI 助手未启用");
        }
        String apiKey = aiProperties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new AiNotConfiguredException("未配置 SILICONFLOW_API_KEY / app.ai.api-key");
        }
        String rateKey = resolveRateLimitKey(userId, clientIp, authenticated);
        aiRateLimiter.checkAndConsumeChat(rateKey, authenticated);
        return apiKey.trim();
    }

    private boolean isInternalCaller(String clientIp) {
        return clientIp != null && clientIp.startsWith("internal:");
    }

    private String resolveRateLimitKey(Long userId, String clientIp, boolean authenticated) {
        if (authenticated && userId != null) {
            return "user:" + userId;
        }
        if (clientIp != null && !clientIp.isBlank()) {
            return "ip:" + clientIp.trim();
        }
        return "guest";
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

    private List<AiChatMessageDto> trimHistory(List<AiChatMessageDto> input) {
        List<AiChatMessageDto> list = new ArrayList<>();
        if (input == null) {
            return list;
        }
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
            return new ArrayList<>(list.subList(list.size() - max, list.size()));
        }
        return list;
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

    private static boolean shouldRetryFallback(String msg) {
        if (msg == null) {
            return false;
        }
        return msg.contains("模型服务异常")
                || msg.contains("内容为空")
                || msg.contains("工具调用")
                || msg.contains("HTTP")
                || msg.contains("timeout")
                || msg.contains("超时");
    }

    private static RuntimeException wrapModelError(Throwable e) {
        if (e instanceof AiNotConfiguredException configured) {
            return configured;
        }
        if (e instanceof IllegalArgumentException illegal) {
            return illegal;
        }
        String msg = rootMessage(e);
        if (msg.contains("401") || msg.toLowerCase().contains("unauthorized")
                || msg.toLowerCase().contains("invalid api key")) {
            return new AiNotConfiguredException("API Key 无效或未授权，请检查 SILICONFLOW_API_KEY");
        }
        return new IllegalArgumentException("模型服务异常：" + msg);
    }

    private static String rootMessage(Throwable e) {
        Throwable cur = e;
        while (cur.getCause() != null && cur.getCause() != cur) {
            cur = cur.getCause();
        }
        String msg = cur.getMessage();
        return msg != null && !msg.isBlank() ? msg : e.getClass().getSimpleName();
    }

    private void sendStreamError(SseEmitter emitter, String message) {
        try {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("type", "error");
            map.put("message", message != null ? message : "Agent 执行失败");
            emitter.send(SseEmitter.event().data(objectMapper.writeValueAsString(map)));
            emitter.complete();
        } catch (Exception ex) {
            emitter.completeWithError(ex);
        }
    }

    private void sendSafe(SseEmitter emitter, String json) {
        try {
            synchronized (emitter) {
                emitter.send(SseEmitter.event().data(json));
            }
        } catch (Exception e) {
            log.debug("SSE send failed: {}", e.getMessage());
        }
    }

    private void completeSafe(SseEmitter emitter) {
        try {
            synchronized (emitter) {
                emitter.complete();
            }
        } catch (Exception ignored) {
            // ignore
        }
    }

    private String toStreamJson(String type, String content, String model) {
        try {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("type", type);
            if (content != null) {
                map.put("content", content);
            }
            if (model != null) {
                map.put("model", model);
            }
            return objectMapper.writeValueAsString(map);
        } catch (Exception e) {
            return "{\"type\":\"" + type + "\"}";
        }
    }

    private String toChainStepJson(int step, String title, String description, String status) {
        try {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("type", "chain_step");
            map.put("step", step);
            map.put("title", title);
            map.put("description", description);
            map.put("status", status);
            return objectMapper.writeValueAsString(map);
        } catch (Exception e) {
            return "{\"type\":\"chain_step\"}";
        }
    }
}
