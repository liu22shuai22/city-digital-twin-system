package com.citydt.service.impl;

import com.citydt.config.StreetAnalysisProperties;
import com.citydt.model.dto.ImageAnalysisResultDto;
import com.citydt.model.dto.StreetAnalysisRemoteResult;
import com.citydt.service.ImageAnalysisService;
import com.citydt.service.StreetAnalysisClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

@Service
public class StreetAnalysisClientImpl implements StreetAnalysisClient {

    private static final Logger log = LoggerFactory.getLogger(StreetAnalysisClientImpl.class);

    private final StreetAnalysisProperties properties;
    private final ImageAnalysisService localAnalysisService;
    private final RestTemplate restTemplate;

    public StreetAnalysisClientImpl(
            StreetAnalysisProperties properties,
            ImageAnalysisService localAnalysisService) {
        this.properties = properties;
        this.localAnalysisService = localAnalysisService;
        this.restTemplate = createRestTemplate();
    }

    @Override
    public ImageAnalysisResultDto analyze(Path imagePath) {
        if (!Files.isRegularFile(imagePath)) {
            log.error("街景分析图片不存在: {}", imagePath);
            return ImageAnalysisResultDto.failed("图片文件未找到，请重新上传");
        }

        if (properties.isEnabled()) {
            ImageAnalysisResultDto remote = tryRemoteAnalysis(imagePath);
            if (remote != null) {
                return remote;
            }
        }

        if (properties.isFallbackLocal()) {
            log.warn("SegFormer 服务不可用，降级为本地像素分析");
            ImageAnalysisResultDto local = localAnalysisService.analyzeImage(imagePath);
            if (local.isSuccess()) {
                local.setSuccess(false);
                local.setComfortScore(null);
                local.setGreenRatio(null);
                local.setOpenness(null);
                local.setEnclosure(null);
                local.setEvaluation(
                        "SegFormer 服务暂不可用，已跳过本地估算。"
                                + "请确认 Python 分析服务已启动（8090 端口）后重新拍摄");
            }
            return local;
        }

        return ImageAnalysisResultDto.failed(
                "SegFormer 分析服务不可用，请确认 Python 服务已启动（8090 端口）后重新拍摄");
    }

    private ImageAnalysisResultDto tryRemoteAnalysis(Path imagePath) {
        try {
            String url = properties.getBaseUrl().replaceAll("/$", "") + "/analyze";

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new FileSystemResource(imagePath.toFile()));

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);
            ResponseEntity<StreetAnalysisRemoteResult> response = restTemplate.postForEntity(
                    url, requestEntity, StreetAnalysisRemoteResult.class);

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                log.warn("SegFormer 服务 HTTP {}: {}", response.getStatusCode(), response.getBody());
                return null;
            }

            return toDto(response.getBody());
        } catch (RestClientException e) {
            log.warn("调用 SegFormer 分析服务失败: {}", e.getMessage());
            return null;
        } catch (Exception e) {
            log.warn("调用 SegFormer 分析服务异常: {}", e.getMessage());
            return null;
        }
    }

    private ImageAnalysisResultDto toDto(StreetAnalysisRemoteResult remote) {
        if (remote.isSuccess()) {
            ImageAnalysisResultDto dto = new ImageAnalysisResultDto();
            dto.setGreenRatio(remote.getGreenRatio());
            dto.setOpenness(remote.getOpenness());
            dto.setEnclosure(remote.getEnclosure());
            dto.setComfortScore(remote.getComfortScore());
            dto.setEvaluation(remote.getEvaluation());
            dto.setSuccess(true);
            return dto;
        }

        String message = remote.getEvaluation();
        if (message == null || message.isBlank()) {
            message = "未识别为室外街景，请对准街道重新拍摄";
        }
        return ImageAnalysisResultDto.failed(message);
    }

    private RestTemplate createRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(properties.getTimeoutSeconds()));
        return new RestTemplate(factory);
    }
}
