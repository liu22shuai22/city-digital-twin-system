package com.citydt.service.ai;

import com.citydt.config.AiProperties;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import dev.langchain4j.service.AiServices;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class CitizenAssistantFactory {

    private final AiProperties aiProperties;
    private final AiAgentToolExecutor agentTools;
    private final AgentMemoryStore memoryStore;
    private final ConcurrentHashMap<String, CitizenAssistant> assistantCache = new ConcurrentHashMap<>();

    public CitizenAssistantFactory(
            AiProperties aiProperties,
            AiAgentToolExecutor agentTools,
            AgentMemoryStore memoryStore) {
        this.aiProperties = aiProperties;
        this.agentTools = agentTools;
        this.memoryStore = memoryStore;
    }

    public ChatModel chatModel(String modelName) {
        return buildChatModel(modelName);
    }

    public CitizenAssistant assistant(String modelName) {
        String key = cacheKey(modelName);
        return assistantCache.computeIfAbsent(key, ignored -> createAssistant(modelName));
    }

    /** API Key 变更或测试场景下清缓存 */
    public void clearCache() {
        assistantCache.clear();
    }

    private String cacheKey(String modelName) {
        return (modelName == null ? "" : modelName)
                + "|think=" + aiProperties.isThinkingEnabled()
                + "|effort=" + normalizeEffort(aiProperties.getReasoningEffort());
    }

    private CitizenAssistant createAssistant(String modelName) {
        int maxHistory = Math.max(4, aiProperties.getMaxHistoryMessages() + 4);
        return AiServices.builder(CitizenAssistant.class)
                .chatModel(buildChatModel(modelName))
                .streamingChatModel(buildStreamingChatModel(modelName))
                .tools(agentTools)
                .chatMemoryProvider(memoryStore.provider(maxHistory))
                .maxSequentialToolsInvocations(Math.max(1, aiProperties.getMaxToolRounds()))
                .build();
    }

    private ChatModel buildChatModel(String modelName) {
        OpenAiChatModel.OpenAiChatModelBuilder builder = OpenAiChatModel.builder()
                .baseUrl(trimTrailingSlash(aiProperties.getBaseUrl()))
                .apiKey(blankToPlaceholder(aiProperties.getApiKey()))
                .modelName(modelName)
                .temperature(aiProperties.getTemperature())
                .maxTokens(aiProperties.getMaxTokens())
                .timeout(Duration.ofSeconds(Math.max(15, aiProperties.getTimeoutSeconds())))
                .logRequests(false)
                .logResponses(false);
        applyThinking(builder, modelName);
        return builder.build();
    }

    private StreamingChatModel buildStreamingChatModel(String modelName) {
        OpenAiStreamingChatModel.OpenAiStreamingChatModelBuilder builder = OpenAiStreamingChatModel.builder()
                .baseUrl(trimTrailingSlash(aiProperties.getBaseUrl()))
                .apiKey(blankToPlaceholder(aiProperties.getApiKey()))
                .modelName(modelName)
                .temperature(aiProperties.getTemperature())
                .maxTokens(aiProperties.getMaxTokens())
                .timeout(Duration.ofSeconds(Math.max(15, aiProperties.getTimeoutSeconds())))
                .logRequests(false)
                .logResponses(false);
        applyThinking(builder, modelName);
        return builder.build();
    }

    /**
     * 关键点：LangChain4j 默认 returnThinking=false，即使模型吐出 reasoning_content
     * 也不会触发 onPartialThinking，前端就只有「直接回答」。
     */
    private void applyThinking(OpenAiChatModel.OpenAiChatModelBuilder builder, String modelName) {
        if (!supportsThinking(modelName)) {
            return;
        }
        boolean on = aiProperties.isThinkingEnabled();
        builder.returnThinking(on).sendThinking(on);
        if (on) {
            builder.reasoningEffort(normalizeEffort(aiProperties.getReasoningEffort()));
        }
        Map<String, Object> custom = thinkingCustomParams(modelName, on);
        if (!custom.isEmpty()) {
            builder.customParameters(custom);
        }
    }

    private void applyThinking(OpenAiStreamingChatModel.OpenAiStreamingChatModelBuilder builder, String modelName) {
        if (!supportsThinking(modelName)) {
            return;
        }
        boolean on = aiProperties.isThinkingEnabled();
        builder.returnThinking(on).sendThinking(on);
        if (on) {
            builder.reasoningEffort(normalizeEffort(aiProperties.getReasoningEffort()));
        }
        Map<String, Object> custom = thinkingCustomParams(modelName, on);
        if (!custom.isEmpty()) {
            builder.customParameters(custom);
        }
    }

    private static boolean supportsThinking(String modelName) {
        if (modelName == null) {
            return false;
        }
        String m = modelName.toLowerCase(Locale.ROOT);
        return m.contains("deepseek-v4")
                || m.contains("deepseek-r1")
                || m.contains("qwq")
                || m.contains("glm-z1")
                || m.contains("thinking");
    }

    private Map<String, Object> thinkingCustomParams(String modelName, boolean enabled) {
        String m = modelName.toLowerCase(Locale.ROOT);
        Map<String, Object> params = new LinkedHashMap<>();
        if (m.contains("deepseek-v4")) {
            params.put("thinking", Map.of("type", enabled ? "enabled" : "disabled"));
        } else if (enabled && m.contains("deepseek-r1")) {
            // 硅基流动 R1：限制思考长度，避免拖太久
            params.put("thinking_budget", Math.min(2048, Math.max(512, aiProperties.getMaxTokens() / 2)));
        }
        return params;
    }

    private static String normalizeEffort(String effort) {
        if (effort == null || effort.isBlank()) {
            return "high";
        }
        String e = effort.trim().toLowerCase(Locale.ROOT);
        if ("max".equals(e) || "high".equals(e) || "low".equals(e)) {
            return e;
        }
        return "high";
    }

    private static String blankToPlaceholder(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            return "not-configured";
        }
        return apiKey.trim();
    }

    private static String trimTrailingSlash(String url) {
        if (url == null || url.isBlank()) {
            return "https://api.siliconflow.cn/v1";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
