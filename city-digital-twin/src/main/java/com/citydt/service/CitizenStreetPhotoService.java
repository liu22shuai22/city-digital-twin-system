package com.citydt.service;

import com.citydt.model.dto.PublicStreetPhotoDto;
import com.citydt.model.dto.StreetPhotoUploadResultDto;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface CitizenStreetPhotoService {
    StreetPhotoUploadResultDto uploadAndAnalyzePhoto(MultipartFile file, Long userId, Double lng, Double lat);

    PublicStreetPhotoDto getPhotoById(Long photoId, Long userId);

    List<PublicStreetPhotoDto> getPhotosByBounds(Double minLng, Double maxLng, Double minLat, Double maxLat);

    List<PublicStreetPhotoDto> getPhotosByUserId(Long userId);
}
