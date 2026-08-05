package com.citydt.service;

import com.citydt.model.dto.ImageGenerationResultDto;

import java.util.List;

public interface ImageGenerationService {

    ImageGenerationResultDto generateImage(
            Long userId,
            String prompt,
            String negativePrompt,
            String imageSize,
            Long photoId);

    List<ImageGenerationResultDto> listMyImages(Long userId, int limit);
}
