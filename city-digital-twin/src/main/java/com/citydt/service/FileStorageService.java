package com.citydt.service;

import com.citydt.model.dto.UploadResultDto;
import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {
    UploadResultDto storeFeedbackImage(MultipartFile file);

    UploadResultDto storeAvatarImage(MultipartFile file);
}
