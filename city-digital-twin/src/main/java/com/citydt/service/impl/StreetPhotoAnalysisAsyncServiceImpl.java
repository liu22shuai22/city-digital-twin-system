package com.citydt.service.impl;

import com.citydt.config.UploadProperties;
import com.citydt.mapper.CitizenStreetPhotoMapper;
import com.citydt.model.dto.ImageAnalysisResultDto;
import com.citydt.service.StreetAnalysisClient;
import com.citydt.service.StreetPhotoAnalysisAsyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;

@Service
public class StreetPhotoAnalysisAsyncServiceImpl implements StreetPhotoAnalysisAsyncService {

    private static final Logger log = LoggerFactory.getLogger(StreetPhotoAnalysisAsyncServiceImpl.class);

    private final CitizenStreetPhotoMapper photoMapper;
    private final StreetAnalysisClient streetAnalysisClient;
    private final UploadProperties uploadProperties;

    public StreetPhotoAnalysisAsyncServiceImpl(
            CitizenStreetPhotoMapper photoMapper,
            StreetAnalysisClient streetAnalysisClient,
            UploadProperties uploadProperties) {
        this.photoMapper = photoMapper;
        this.streetAnalysisClient = streetAnalysisClient;
        this.uploadProperties = uploadProperties;
    }

    @Override
    @Async("streetPhotoExecutor")
    public void analyzeAsync(Long photoId, String imageRelativePath) {
        if (photoId == null || imageRelativePath == null || imageRelativePath.isBlank()) {
            return;
        }

        Path imagePath = resolveImagePath(imageRelativePath);
        log.info("开始异步街景分析 photoId={} path={}", photoId, imagePath);

        ImageAnalysisResultDto result;
        try {
            result = streetAnalysisClient.analyze(imagePath);
        } catch (Exception e) {
            log.error("街景分析异常 photoId={}", photoId, e);
            result = ImageAnalysisResultDto.failed("分析过程出错，请重新拍摄");
        }

        String status = result.isSuccess() ? "completed" : "failed";
        photoMapper.updateAnalysisResult(
                photoId,
                result.getGreenRatio(),
                result.getOpenness(),
                result.getEnclosure(),
                result.getComfortScore(),
                result.getEvaluation(),
                status,
                LocalDateTime.now()
        );
        log.info("街景分析完成 photoId={} status={}", photoId, status);
    }

    private Path resolveImagePath(String imageRelativePath) {
        String normalized = imageRelativePath.startsWith("/")
                ? imageRelativePath.substring(1)
                : imageRelativePath;
        String base = uploadProperties.getPublicBasePath().replaceFirst("^/", "");
        if (normalized.startsWith(base + "/")) {
            return Paths.get(uploadProperties.getDir(), normalized.substring(base.length() + 1))
                    .toAbsolutePath().normalize();
        }
        if (normalized.startsWith("photos/")) {
            return Paths.get("static", normalized).toAbsolutePath().normalize();
        }
        return Paths.get(normalized).toAbsolutePath().normalize();
    }
}
