package com.citydt.service;

import com.citydt.model.dto.ImageGenerationResultDto;

public interface ImageGenerationService {

    ImageGenerationResultDto generateImage(String prompt, String negativePrompt, String imageSize);
}
