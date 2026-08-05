package com.citydt.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.ai")
public class AiProperties {

    private boolean enabled = true;

    /** 硅基流动 API Key，建议通过环境变量 SILICONFLOW_API_KEY 注入 */
    private String apiKey = "";

    private String baseUrl = "https://api.siliconflow.cn/v1";

    /** 主模型（须在硅基流动控制台可用，见 https://cloud.siliconflow.cn/models） */
    private String model = "deepseek-ai/DeepSeek-V4-Pro";

    /** 主模型失败时自动重试的备用模型（可留空关闭） */
    private String fallbackModel = "Qwen/Qwen2.5-7B-Instruct";

    private int maxTokens = 1024;

    private double temperature = 0.6;

    private int timeoutSeconds = 60;

    /** 单次请求最多携带的历史轮数（user+assistant 各算一条） */
    private int maxHistoryMessages = 20;

    /** 已登录用户每分钟最大对话请求次数，0 表示不限制 */
    private int rateLimitPerMinute = 10;

    /** 未登录游客每分钟最大对话请求次数（通常更严），0 表示不限制 */
    private int guestRateLimitPerMinute = 5;

    /** 文生图每用户每分钟最大次数，0 表示不限制 */
    private int imageRateLimitPerMinute = 3;

    /** 单次对话允许的最大工具调用轮次，防止连环 tool_calls */
    private int maxToolRounds = 5;

    /** 触发限流时提示的冷却秒数（仅文案，实际按分钟窗口） */
    private int rateLimitCooldownSeconds = 60;

    /** 是否开放流式接口 */
    private boolean streamEnabled = true;

    /**
     * DeepSeek-V4 深度思考开关。开启后流式会推 reasoning（前端「思考过程」）。
     * 思考 token 计入 maxTokens，建议同时提高 max-tokens。
     */
    private boolean thinkingEnabled = true;

    /** 思考力度：high（默认）或 max（更慢更贵，适合复杂办事） */
    private String reasoningEffort = "high";

    /** 文生图 / 图生图模型（硅基流动模型广场） */
    private String imageModel = "Kwai-Kolors/Kolors";

    /** 提示词增强用的轻量聊天模型 */
    private String imagePromptModel = "Qwen/Qwen2.5-7B-Instruct";

    /** 系统知识 RAG（FAQ / 使用说明） */
    private Rag rag = new Rag();

    @Data
    public static class Rag {
        /** 总开关；关闭后工具返回明确提示，Agent 仍可用业务工具 */
        private boolean enabled = true;

        /** 硅基流动 Embedding 模型名（勿对 BGE 传 dimensions） */
        private String embeddingModel = "BAAI/bge-m3";

        private int topK = 4;

        /** 向量检索最低相似度（0~1）；过低结果会被过滤，再走词法兜底 */
        private double minScore = 0.45;

        /** classpath 下语料目录，如 rag → classpath:rag/*.md */
        private String classpathLocation = "rag";
    }
}
