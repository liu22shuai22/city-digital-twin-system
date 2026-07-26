package com.citydt.service;

import com.citydt.model.dto.StreetPhotoUploadResultDto;
import com.citydt.model.entity.CitizenStreetPhoto;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface CitizenStreetPhotoService {
    StreetPhotoUploadResultDto uploadAndAnalyzePhoto(MultipartFile file, Long userId, Double lng, Double lat);

    CitizenStreetPhoto getPhotoById(Long photoId, Long userId);
    
    List<CitizenStreetPhoto> getPhotosByBounds(Double minLng, Double maxLng, Double minLat, Double maxLat);
    
    List<CitizenStreetPhoto> getPhotosByUserId(Long userId);
}