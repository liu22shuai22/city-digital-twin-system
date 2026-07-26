package com.citydt.model.dto;

import lombok.Data;

@Data
public class ImageGenerationResultDto {
    private String imageUrl;
    private String prompt;
    private String originalPrompt;
    private String model;
    private long processingTimeMs;
}
