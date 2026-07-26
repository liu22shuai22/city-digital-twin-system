package com.citydt.model.dto;

import lombok.Data;

@Data
public class ImageGenerationRequestDto {
    private String prompt;
    private String negativePrompt;
    private String imageSize = "1024x1024";
}
