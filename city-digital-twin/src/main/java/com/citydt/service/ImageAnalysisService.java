package com.citydt.service;

import com.citydt.model.dto.ImageAnalysisResultDto;

import java.nio.file.Path;

public interface ImageAnalysisService {
    ImageAnalysisResultDto analyzeImage(Path imagePath);
}