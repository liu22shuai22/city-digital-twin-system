package com.citydt.service;

import com.citydt.model.dto.UploadResultDto;
import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {
    UploadResultDto storeFeedbackImage(MultipartFile file);

    UploadResultDto storeAvatarImage(MultipartFile file);

    /** 将远程/生成结果字节写入本地 uploads，返回对外 URL */
    UploadResultDto storeBytes(byte[] data, String subDir, String preferredExt);

    /** 解析 /uploads/... 为本地绝对路径；非本站路径返回 null */
    java.nio.file.Path resolveLocalUploadPath(String publicUrl);
}
