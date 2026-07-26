package com.citydt.service;

import com.citydt.model.dto.ImageAnalysisResultDto;

import java.nio.file.Path;

public interface StreetAnalysisClient {
    ImageAnalysisResultDto analyze(Path imagePath);
}
