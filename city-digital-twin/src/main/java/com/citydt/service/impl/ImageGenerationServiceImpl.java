package com.citydt.service.impl;

import com.citydt.config.AiProperties;
import com.citydt.model.dto.ImageGenerationResultDto;
import com.citydt.service.ImageGenerationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Service
public class ImageGenerationServiceImpl implements ImageGenerationService {

    private static final Logger log = LoggerFactory.getLogger(ImageGenerationServiceImpl.class);
    private static final String KOLORS_MODEL = "Kwai-Kolors/Kolors";
    private static final String ENHANCE_MODEL = "Qwen/Qwen2.5-7B-Instruct";

    private static final String ENHANCE_PROMPT_SYSTEM = """
            你是一个专业的 AI 图像生成提示词工程师。你的唯一任务是将用户的口语化中文描述转换为高质量的文生图提示词。

            【处理规则】
            1. 去除用户的指令性词汇，如"帮我生成"、"给我画"、"请画一张"、"我想要"等，只保留核心的画面描述内容。
            2. 将模糊的中文描述转化为具体的、视觉化的画面描述。
            3. 自动补充适合的风格、光线、构图、质量等修饰词，使提示词更专业。
            4. 如果用户提到地点名称（如"大连东软"），要理解为该地点的街景/建筑/环境，而不是人物肖像。
            5. 如果用户提到抽象概念（如"夜雨街角"、"赛博都市"），要转化为具体的画面元素和氛围描述。
            6. 优先输出中文提示词，因为目标模型 Kolors 对中文理解较好；同时可以在末尾补充英文关键词增强效果。
            7. 只输出增强后的提示词文本，不要加任何解释、前缀或后缀。

            【输出格式】
            直接输出一行高质量的图像生成提示词，中文为主，可夹杂英文质量词。

            【示例】
            输入：帮我生成一个大连东软
            输出：一张高质量的城市校园街景照片，大连东软信息学院，现代建筑风格，宽敞的校园广场，绿树成荫的步道，蓝天白云，真实摄影风格，自然光线，超高清细节，8K，architectural photography, photorealistic, detailed

            输入：夜雨街角
            输出：城市街角雨夜场景，湿漉漉的柏油路面倒映着霓虹灯光，复古路灯发出暖黄色光芒，行人撑着伞匆匆走过，两侧是老旧的砖墙建筑，电影级氛围感，cinematic lighting, rainy night, neon reflections, moody atmosphere, photorealistic, 8K
            """;

    private final AiProperties aiProperties;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient;

    public ImageGenerationServiceImpl(AiProperties aiProperties) {
        this.aiProperties = aiProperties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .build();
    }

    @Override
    public ImageGenerationResultDto generateImage(String prompt, String negativePrompt, String imageSize) {
        long startTime = System.currentTimeMillis();

        String apiKey = aiProperties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("AI 图片生成服务未配置 API Key，请联系管理员");
        }

        String baseUrl = trimTrailingSlash(aiProperties.getBaseUrl());

        // Step 1: 用 LLM 增强用户输入的口语化提示词
        String enhancedPrompt;
        try {
            enhancedPrompt = enhancePrompt(prompt, apiKey, baseUrl);
            log.info("提示词增强完成，原始: [{}] -> 增强: [{}]", prompt, enhancedPrompt);
        } catch (Exception e) {
            log.warn("提示词增强失败，将使用原始提示词: {}", e.getMessage());
            enhancedPrompt = prompt;
        }

        try {
            ObjectNode requestBody = objectMapper.createObjectNode();
            requestBody.put("model", KOLORS_MODEL);
            requestBody.put("prompt", enhancedPrompt);
            requestBody.put("image_size", imageSize != null ? imageSize : "1024x1024");
            requestBody.put("n", 1);

            if (negativePrompt != null && !negativePrompt.isBlank()) {
                requestBody.put("negative_prompt", negativePrompt);
            }

            String requestJson = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/images/generations"))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(120))
                    .POST(HttpRequest.BodyPublishers.ofString(requestJson, StandardCharsets.UTF_8))
                    .build();

            log.info("调用硅基流动 Kolors 图片生成 API，prompt: {}", enhancedPrompt);

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.error("Kolors API 调用失败，状态码: {}，响应: {}", response.statusCode(), response.body());
                throw new IllegalStateException("图片生成服务调用失败: HTTP " + response.statusCode());
            }

            JsonNode responseNode = objectMapper.readTree(response.body());
            JsonNode dataNode = responseNode.path("data");

            if (dataNode.isArray() && dataNode.size() > 0) {
                JsonNode firstImage = dataNode.get(0);
                String imageUrl = firstImage.path("url").asText();

                long processingTime = System.currentTimeMillis() - startTime;
                log.info("Kolors 图片生成成功，耗时: {}ms", processingTime);

                ImageGenerationResultDto result = new ImageGenerationResultDto();
                result.setImageUrl(imageUrl);
                result.setPrompt(enhancedPrompt);
                result.setOriginalPrompt(prompt);
                result.setModel(KOLORS_MODEL);
                result.setProcessingTimeMs(processingTime);
                return result;
            } else {
                throw new IllegalStateException("图片生成服务返回数据格式异常");
            }

        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.error("Kolors 图片生成异常", e);
            throw new IllegalStateException("图片生成服务异常: " + e.getMessage());
        }
    }

    /**
     * 使用轻量级 LLM 将用户的口语化输入增强为高质量的图像生成提示词
     */
    private String enhancePrompt(String userPrompt, String apiKey, String baseUrl) throws Exception {
        ObjectNode requestBody = objectMapper.createObjectNode();
        requestBody.put("model", ENHANCE_MODEL);
        requestBody.put("max_tokens", 512);
        requestBody.put("temperature", 0.3);
        requestBody.put("stream", false);

        ArrayNode messages = requestBody.putArray("messages");
        messages.addObject()
                .put("role", "system")
                .put("content", ENHANCE_PROMPT_SYSTEM);
        messages.addObject()
                .put("role", "user")
                .put("content", userPrompt);

        String requestJson = objectMapper.writeValueAsString(requestBody);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/chat/completions"))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofString(requestJson, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IllegalStateException("提示词增强服务调用失败: HTTP " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        String enhanced = root.path("choices").path(0).path("message").path("content").asText("").trim();

        if (enhanced.isBlank()) {
            throw new IllegalStateException("提示词增强返回内容为空");
        }

        // 清理可能的引号或多余格式
        enhanced = enhanced.replace("\"", "").replace("'", "").trim();

        return enhanced;
    }

    private String trimTrailingSlash(String url) {
        if (url == null || url.isEmpty()) {
            return "https://api.siliconflow.cn/v1";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
