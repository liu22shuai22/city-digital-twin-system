package com.citydt.service;

import com.citydt.model.dto.StreetViewPointDto;
import com.citydt.model.dto.VitalityMapDto;

import java.util.List;

public interface VitalityService {

    List<StreetViewPointDto> getVitalityByBbox(String bboxWkt);

    List<VitalityMapDto> getVitalityMapData(Double minLng, Double minLat, Double maxLng, Double maxLat);
}
