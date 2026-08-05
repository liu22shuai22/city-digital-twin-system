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

    @Override
    public UploadResultDto storeBytes(byte[] data, String subDir, String preferredExt) {
        if (data == null || data.length == 0) {
            throw new IllegalArgumentException("图片数据为空");
        }
        long maxBytes = (long) uploadProperties.getMaxSizeMb() * 1024 * 1024 * 4;
        if (data.length > maxBytes) {
            throw new IllegalArgumentException("图片过大，无法保存");
        }
        String ext = preferredExt == null || preferredExt.isBlank() ? "jpg" : preferredExt.toLowerCase(Locale.ROOT);
        if ("jpeg".equals(ext)) {
            ext = "jpg";
        }
        if (!ALLOWED_EXT.contains(ext)) {
            ext = "jpg";
        }
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String dirName = subDir == null || subDir.isBlank() ? "ai-generated" : subDir;
        Path dir = Paths.get(uploadProperties.getDir(), dirName).toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
            Path target = dir.resolve(fileName);
            Files.write(target, data);
            String publicUrl = uploadProperties.getPublicBasePath() + "/" + dirName + "/" + fileName;
            return new UploadResultDto(publicUrl, fileName);
        } catch (IOException e) {
            throw new IllegalArgumentException("图片保存失败，请重试");
        }
    }

    @Override
    public Path resolveLocalUploadPath(String publicUrl) {
        if (publicUrl == null || publicUrl.isBlank()) {
            return null;
        }
        String base = uploadProperties.getPublicBasePath();
        if (base == null) {
            base = "/uploads";
        }
        String path = publicUrl.trim();
        int idx = path.indexOf(base);
        if (idx < 0) {
            return null;
        }
        String relative = path.substring(idx + base.length());
        while (relative.startsWith("/")) {
            relative = relative.substring(1);
        }
        if (relative.isBlank() || relative.contains("..")) {
            return null;
        }
        Path root = Paths.get(uploadProperties.getDir()).toAbsolutePath().normalize();
        Path file = root.resolve(relative.replace('\\', '/')).normalize();
        if (!file.startsWith(root) || !Files.isRegularFile(file)) {
            return null;
        }
        return file;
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
