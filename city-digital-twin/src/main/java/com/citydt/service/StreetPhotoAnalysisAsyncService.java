package com.citydt.service;

public interface StreetPhotoAnalysisAsyncService {
    void analyzeAsync(Long photoId, String imageRelativePath);
}
