package com.citydt.model.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ImageGenerationResultDto {
    private Long id;
    private String imageUrl;
    private String prompt;
    private String originalPrompt;
    private String model;
    private String mode;
    private Long sourcePhotoId;
    private long processingTimeMs;
    private LocalDateTime createdAt;
}
