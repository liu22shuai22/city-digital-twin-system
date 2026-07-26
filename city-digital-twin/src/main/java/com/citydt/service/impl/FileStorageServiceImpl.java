package com.citydt.service.impl;

import com.citydt.config.UploadProperties;
import com.citydt.model.dto.UploadResultDto;
import com.citydt.service.FileStorageService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageServiceImpl implements FileStorageService {

    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private static final int AVATAR_MAX_MB = 2;

    private final UploadProperties uploadProperties;

    public FileStorageServiceImpl(UploadProperties uploadProperties) {
        this.uploadProperties = uploadProperties;
    }

    @Override
    public UploadResultDto storeFeedbackImage(MultipartFile file) {
        return storeImage(file, "feedback", (long) uploadProperties.getMaxSizeMb() * 1024 * 1024,
                uploadProperties.getMaxSizeMb());
    }

    @Override
    public UploadResultDto storeAvatarImage(MultipartFile file) {
        return storeImage(file, "avatar", (long) AVATAR_MAX_MB * 1024 * 1024, AVATAR_MAX_MB);
    }

    private UploadResultDto storeImage(MultipartFile file, String subDir, long maxBytes, int maxMbLabel) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择要上传的图片");
        }
        if (file.getSize() > maxBytes) {
            throw new IllegalArgumentException("图片不能超过 " + maxMbLabel + "MB");
        }

        String ext = resolveExtension(file.getOriginalFilename(), file.getContentType());
        if (!ALLOWED_EXT.contains(ext)) {
            throw new IllegalArgumentException("仅支持 JPG、PNG、WEBP、GIF 格式");
        }

        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path dir = Paths.get(uploadProperties.getDir(), subDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
            Path target = dir.resolve(fileName);
            file.transferTo(target.toFile());
            String publicUrl = uploadProperties.getPublicBasePath() + "/" + subDir + "/" + fileName;
            return new UploadResultDto(publicUrl, fileName);
        } catch (IOException e) {
            throw new IllegalArgumentException("图片保存失败，请重试");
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
}
