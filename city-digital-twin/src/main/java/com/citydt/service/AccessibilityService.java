package com.citydt.service;

import com.citydt.model.dto.GeoJsonFeature;
import com.citydt.model.dto.ServiceAreaPropertiesDto;
import com.fasterxml.jackson.databind.JsonNode;

public interface AccessibilityService {

    GeoJsonFeature<JsonNode, ServiceAreaPropertiesDto> calculateServiceArea(
            double lng, double lat, String facilityType, double maxDist);
}
