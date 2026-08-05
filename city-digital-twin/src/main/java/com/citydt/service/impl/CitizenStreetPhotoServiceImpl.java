package com.citydt.service.impl;

import com.citydt.config.UploadProperties;
import com.citydt.mapper.CitizenStreetPhotoMapper;
import com.citydt.model.dto.PublicStreetPhotoDto;
import com.citydt.model.dto.StreetPhotoUploadResultDto;
import com.citydt.model.entity.CitizenStreetPhoto;
import com.citydt.service.CitizenStreetPhotoService;
import com.citydt.service.StreetPhotoAnalysisAsyncService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CitizenStreetPhotoServiceImpl implements CitizenStreetPhotoService {

    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private static final String PHOTO_SUB_DIR = "photos";

    private final UploadProperties uploadProperties;

    @Autowired
    private CitizenStreetPhotoMapper photoMapper;

    @Autowired
    private StreetPhotoAnalysisAsyncService analysisAsyncService;

    public CitizenStreetPhotoServiceImpl(UploadProperties uploadProperties) {
        this.uploadProperties = uploadProperties;
    }

    @Override
    public StreetPhotoUploadResultDto uploadAndAnalyzePhoto(MultipartFile file, Long userId, Double lng, Double lat) {
        if (userId == null) {
            throw new IllegalArgumentException("请先登录后再上传");
        }
        validateLocation(lng, lat);

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择要上传的图片");
        }

        String ext = resolveExtension(file.getOriginalFilename(), file.getContentType());
        if (!ALLOWED_EXT.contains(ext)) {
            throw new IllegalArgumentException("仅支持 JPG、PNG、WEBP、GIF 格式");
        }

        long maxBytes = (long) uploadProperties.getMaxSizeMb() * 1024 * 1024;
        if (file.getSize() > maxBytes) {
            throw new IllegalArgumentException("图片不能超过 " + uploadProperties.getMaxSizeMb() + "MB");
        }

        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;

        Path photoDir = Paths.get(uploadProperties.getDir(), PHOTO_SUB_DIR).toAbsolutePath().normalize();
        try {
            Files.createDirectories(photoDir);
            Path target = photoDir.resolve(fileName);
            file.transferTo(target.toFile());
        } catch (IOException e) {
            throw new IllegalArgumentException("图片保存失败，请重试");
        }

        String imageUrl = uploadProperties.getPublicBasePath() + "/" + PHOTO_SUB_DIR + "/" + fileName;

        CitizenStreetPhoto photo = new CitizenStreetPhoto();
        photo.setUserId(userId);
        photo.setLng(lng);
        photo.setLat(lat);
        photo.setGeom("POINT(" + lng + " " + lat + ")");
        photo.setImageUrl(imageUrl);
        photo.setGreenRatio(null);
        photo.setOpenness(null);
        photo.setEnclosure(null);
        photo.setComfortScore(null);
        photo.setEvaluation("AI 语义分割分析中…");
        photo.setStatus("pending");
        photo.setCreatedAt(LocalDateTime.now());
        photo.setProcessedAt(null);

        photoMapper.insertPhotoRecord(photo);
        Long photoId = photo.getId();

        if (photoId != null) {
            analysisAsyncService.analyzeAsync(photoId, imageUrl);
        }

        StreetPhotoUploadResultDto result = new StreetPhotoUploadResultDto();
        result.setPhotoId(photoId);
        result.setImageUrl(imageUrl);
        result.setEvaluation(photo.getEvaluation());
        result.setStatus("pending");
        return result;
    }

    @Override
    public PublicStreetPhotoDto getPhotoById(Long photoId, Long userId) {
        if (photoId == null || userId == null) {
            throw new IllegalArgumentException("无效的照片 ID");
        }
        CitizenStreetPhoto photo = photoMapper.selectByIdAndUserId(photoId, userId);
        if (photo == null) {
            throw new IllegalArgumentException("照片不存在或无权访问");
        }
        return toDto(photo);
    }

    private PublicStreetPhotoDto toDto(CitizenStreetPhoto photo) {
        PublicStreetPhotoDto dto = new PublicStreetPhotoDto();
        dto.setId(photo.getId());
        dto.setLng(photo.getLng());
        dto.setLat(photo.getLat());
        dto.setImageUrl(photo.getImageUrl());
        dto.setGreenRatio(photo.getGreenRatio());
        dto.setOpenness(photo.getOpenness());
        dto.setEnclosure(photo.getEnclosure());
        dto.setComfortScore(photo.getComfortScore());
        dto.setEvaluation(photo.getEvaluation());
        dto.setStatus(photo.getStatus());
        dto.setCreatedAt(photo.getCreatedAt() != null ? photo.getCreatedAt().toString() : "");
        return dto;
    }

    private void validateLocation(Double lng, Double lat) {
        if (lng == null || lat == null) {
            throw new IllegalArgumentException("请先获取拍摄位置");
        }
        if (Math.abs(lng) < 0.0001 && Math.abs(lat) < 0.0001) {
            throw new IllegalArgumentException("定位无效，请重新获取位置后再拍摄");
        }
        if (lng < -180 || lng > 180 || lat < -90 || lat > 90) {
            throw new IllegalArgumentException("定位坐标无效，请重新获取位置");
        }
    }

    private String resolveExtension(String originalName, String contentType) {
        if (originalName != null && originalName.contains(".")) {
            String ext = originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
            if (ALLOWED_EXT.contains(ext)) {
                return "jpg".equals(ext) ? "jpg" : ext;
            }
        }
        if (contentType != null) {
            if (contentType.contains("png")) return "png";
            if (contentType.contains("webp")) return "webp";
            if (contentType.contains("gif")) return "gif";
        }
        return "jpg";
    }

    @Override
    public List<PublicStreetPhotoDto> getPhotosByBounds(Double minLng, Double maxLng, Double minLat, Double maxLat) {
        return photoMapper.selectByBounds(minLng, maxLng, minLat, maxLat).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<PublicStreetPhotoDto> getPhotosByUserId(Long userId) {
        return photoMapper.selectByUserId(userId).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }
}
