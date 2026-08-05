package com.citydt.service.impl;

import com.citydt.config.AiProperties;
import com.citydt.exception.AiNotConfiguredException;
import com.citydt.mapper.CitizenAiImageMapper;
import com.citydt.mapper.CitizenStreetPhotoMapper;
import com.citydt.model.dto.ImageGenerationResultDto;
import com.citydt.model.dto.UploadResultDto;
import com.citydt.model.entity.CitizenAiImage;
import com.citydt.model.entity.CitizenStreetPhoto;
import com.citydt.service.FileStorageService;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class ImageGenerationServiceImpl implements ImageGenerationService {

    private static final Logger log = LoggerFactory.getLogger(ImageGenerationServiceImpl.class);

    private static final String ENHANCE_PROMPT_SYSTEM = """
            你是城市数字孪生平台的街景提示词工程师。把用户的口语描述转为适合文生图/图生图的画面提示词。

            【规则】
            1. 去掉「帮我生成」「画一张」等指令词，只保留画面内容。
            2. 默认主题是城市街道/建筑/公共空间，不要人物特写、动物、船只。
            3. 若基于实拍改造（图生图），强调「在保留原街道结构的前提下」做绿化、铺装、夜间氛围等改造。
            4. 中文为主，末尾可加少量英文质量词。
            5. 只输出一行提示词，不要解释。
            """;

    private final AiProperties aiProperties;
    private final FileStorageService fileStorageService;
    private final CitizenStreetPhotoMapper streetPhotoMapper;
    private final CitizenAiImageMapper aiImageMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient;

    public ImageGenerationServiceImpl(
            AiProperties aiProperties,
            FileStorageService fileStorageService,
            CitizenStreetPhotoMapper streetPhotoMapper,
            CitizenAiImageMapper aiImageMapper) {
        this.aiProperties = aiProperties;
        this.fileStorageService = fileStorageService;
        this.streetPhotoMapper = streetPhotoMapper;
        this.aiImageMapper = aiImageMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Override
    public ImageGenerationResultDto generateImage(
            Long userId,
            String prompt,
            String negativePrompt,
            String imageSize,
            Long photoId) {
        if (userId == null) {
            throw new IllegalArgumentException("请先登录后再使用 AI 生图");
        }
        long startTime = System.currentTimeMillis();

        String apiKey = aiProperties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new AiNotConfiguredException("AI 图片生成未配置 SILICONFLOW_API_KEY");
        }

        String baseUrl = trimTrailingSlash(aiProperties.getBaseUrl());
        String model = blankToDefault(aiProperties.getImageModel(), "Kwai-Kolors/Kolors");
        String userPrompt = prompt == null ? "" : prompt.trim();
        if (userPrompt.isEmpty()) {
            throw new IllegalArgumentException("请输入画面描述");
        }

        String referenceImageDataUri = null;
        String mode = "txt2img";
        if (photoId != null) {
            CitizenStreetPhoto photo = streetPhotoMapper.selectByIdAndUserId(photoId, userId);
            if (photo == null) {
                throw new IllegalArgumentException("街拍不存在或无权使用");
            }
            referenceImageDataUri = loadPhotoAsDataUri(photo.getImageUrl());
            mode = "img2img";
        }

        String enhancedPrompt;
        try {
            enhancedPrompt = enhancePrompt(userPrompt, mode, apiKey, baseUrl);
            log.info("提示词增强完成 [{}] -> [{}]", userPrompt, enhancedPrompt);
        } catch (Exception e) {
            log.warn("提示词增强失败，使用原始描述: {}", e.getMessage());
            enhancedPrompt = userPrompt;
        }

        String remoteUrl;
        try {
            remoteUrl = callImageApi(
                    apiKey,
                    baseUrl,
                    model,
                    enhancedPrompt,
                    negativePrompt,
                    imageSize != null ? imageSize : "1024x1024",
                    referenceImageDataUri);
        } catch (AiNotConfiguredException | IllegalArgumentException e) {
            throw e;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.error("图片生成异常", e);
            throw new IllegalStateException("图片生成失败：" + rootMessage(e));
        }

        UploadResultDto stored;
        try {
            byte[] bytes = downloadBytes(remoteUrl);
            stored = fileStorageService.storeBytes(bytes, "ai-generated", guessExt(remoteUrl));
        } catch (Exception e) {
            log.error("持久化生成图失败，将回退临时 URL: {}", e.getMessage());
            // 仍写入记录，但用临时 URL（约 1 小时有效）——尽量避免
            stored = new UploadResultDto(remoteUrl, null);
        }

        CitizenAiImage row = new CitizenAiImage();
        row.setUserId(userId);
        row.setSourcePhotoId(photoId);
        row.setPrompt(userPrompt.length() > 500 ? userPrompt.substring(0, 500) : userPrompt);
        row.setEnhancedPrompt(enhancedPrompt.length() > 1000 ? enhancedPrompt.substring(0, 1000) : enhancedPrompt);
        row.setImageUrl(stored.getUrl());
        row.setModel(model);
        row.setMode(mode);
        row.setCreatedAt(LocalDateTime.now());
        aiImageMapper.insertRecord(row);

        long processingTime = System.currentTimeMillis() - startTime;
        return toDto(row, processingTime);
    }

    @Override
    public List<ImageGenerationResultDto> listMyImages(Long userId, int limit) {
        if (userId == null) {
            throw new IllegalArgumentException("请先登录");
        }
        int lim = Math.min(50, Math.max(1, limit));
        return aiImageMapper.selectByUserId(userId, lim).stream()
                .map(r -> toDto(r, 0))
                .collect(Collectors.toList());
    }

    private ImageGenerationResultDto toDto(CitizenAiImage row, long processingTimeMs) {
        ImageGenerationResultDto dto = new ImageGenerationResultDto();
        dto.setId(row.getId());
        dto.setImageUrl(row.getImageUrl());
        dto.setPrompt(row.getEnhancedPrompt() != null ? row.getEnhancedPrompt() : row.getPrompt());
        dto.setOriginalPrompt(row.getPrompt());
        dto.setModel(row.getModel());
        dto.setMode(row.getMode());
        dto.setSourcePhotoId(row.getSourcePhotoId());
        dto.setProcessingTimeMs(processingTimeMs);
        dto.setCreatedAt(row.getCreatedAt());
        return dto;
    }

    private String callImageApi(
            String apiKey,
            String baseUrl,
            String model,
            String enhancedPrompt,
            String negativePrompt,
            String imageSize,
            String referenceImageDataUri) throws Exception {
        ObjectNode requestBody = objectMapper.createObjectNode();
        requestBody.put("model", model);
        requestBody.put("prompt", enhancedPrompt);
        requestBody.put("image_size", imageSize);
        // Kolors 用 batch_size；兼容旧字段 n
        requestBody.put("batch_size", 1);
        requestBody.put("n", 1);
        requestBody.put("num_inference_steps", 20);
        requestBody.put("guidance_scale", 7.5);

        if (negativePrompt != null && !negativePrompt.isBlank()) {
            requestBody.put("negative_prompt", negativePrompt);
        } else {
            requestBody.put("negative_prompt", "人物特写, 人脸, 动物, 船只, 低清晰度, 扭曲, 水印");
        }
        if (referenceImageDataUri != null) {
            requestBody.put("image", referenceImageDataUri);
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/images/generations"))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(120))
                .POST(HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(requestBody), StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 429) {
            throw new IllegalStateException("生图请求过于频繁，请稍后再试");
        }
        if (response.statusCode() != 200) {
            log.error("生图 API 失败 status={} body={}", response.statusCode(), abbreviate(response.body()));
            throw new IllegalStateException("图片生成服务调用失败（HTTP " + response.statusCode() + "）");
        }

        JsonNode dataNode = objectMapper.readTree(response.body()).path("data");
        if (!dataNode.isArray() || dataNode.isEmpty()) {
            throw new IllegalStateException("图片生成服务返回数据异常");
        }
        String imageUrl = dataNode.get(0).path("url").asText("");
        if (imageUrl.isBlank()) {
            // 部分模型可能返回 b64_json
            String b64 = dataNode.get(0).path("b64_json").asText("");
            if (!b64.isBlank()) {
                return "data:image/png;base64," + b64;
            }
            throw new IllegalStateException("图片生成服务未返回图片地址");
        }
        return imageUrl;
    }

    private String enhancePrompt(String userPrompt, String mode, String apiKey, String baseUrl) throws Exception {
        String promptModel = blankToDefault(aiProperties.getImagePromptModel(), "Qwen/Qwen2.5-7B-Instruct");
        ObjectNode requestBody = objectMapper.createObjectNode();
        requestBody.put("model", promptModel);
        requestBody.put("max_tokens", 400);
        requestBody.put("temperature", 0.35);
        requestBody.put("stream", false);

        ArrayNode messages = requestBody.putArray("messages");
        messages.addObject().put("role", "system").put("content", ENHANCE_PROMPT_SYSTEM);
        String userContent = "img2img".equals(mode)
                ? "【图生图·街道改造】用户描述：" + userPrompt
                : "【文生图·城市街景】用户描述：" + userPrompt;
        messages.addObject().put("role", "user").put("content", userContent);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/chat/completions"))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(requestBody), StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException("提示词增强失败: HTTP " + response.statusCode());
        }
        String enhanced = objectMapper.readTree(response.body())
                .path("choices").path(0).path("message").path("content").asText("").trim();
        if (enhanced.isBlank()) {
            throw new IllegalStateException("提示词增强返回为空");
        }
        return enhanced.replace("\"", "").replace("'", "").trim();
    }

    private String loadPhotoAsDataUri(String publicUrl) {
        Path local = fileStorageService.resolveLocalUploadPath(publicUrl);
        if (local == null) {
            throw new IllegalArgumentException("无法读取街拍原图，请重新上传后再试");
        }
        try {
            byte[] bytes = Files.readAllBytes(local);
            if (bytes.length > 4 * 1024 * 1024) {
                // 过大时仍尝试，但硅基可能拒；先抛友好错误
                throw new IllegalArgumentException("街拍原图过大，请换一张较小的照片做改造想象");
            }
            String mime = guessMime(local.getFileName().toString());
            return "data:" + mime + ";base64," + Base64.getEncoder().encodeToString(bytes);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("读取街拍原图失败");
        }
    }

    private byte[] downloadBytes(String urlOrData) throws Exception {
        if (urlOrData.startsWith("data:")) {
            int comma = urlOrData.indexOf(',');
            if (comma < 0) {
                throw new IllegalStateException("无效的图片数据");
            }
            return Base64.getDecoder().decode(urlOrData.substring(comma + 1));
        }
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(urlOrData))
                .timeout(Duration.ofSeconds(60))
                .GET()
                .build();
        HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() != 200 || response.body() == null || response.body().length == 0) {
            throw new IllegalStateException("下载生成图失败: HTTP " + response.statusCode());
        }
        return response.body();
    }

    private static String guessExt(String url) {
        String lower = url.toLowerCase(Locale.ROOT);
        if (lower.contains(".png") || lower.startsWith("data:image/png")) {
            return "png";
        }
        if (lower.contains(".webp") || lower.startsWith("data:image/webp")) {
            return "webp";
        }
        return "jpg";
    }

    private static String guessMime(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        if (lower.endsWith(".gif")) {
            return "image/gif";
        }
        return "image/jpeg";
    }

    private static String blankToDefault(String v, String def) {
        return v == null || v.isBlank() ? def : v.trim();
    }

    private static String trimTrailingSlash(String url) {
        if (url == null || url.isBlank()) {
            return "https://api.siliconflow.cn/v1";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private static String rootMessage(Throwable e) {
        Throwable cur = e;
        while (cur.getCause() != null && cur.getCause() != cur) {
            cur = cur.getCause();
        }
        return cur.getMessage() != null ? cur.getMessage() : e.toString();
    }

    private static String abbreviate(String s) {
        if (s == null) {
            return "";
        }
        return s.length() > 400 ? s.substring(0, 400) + "…" : s;
    }
}
