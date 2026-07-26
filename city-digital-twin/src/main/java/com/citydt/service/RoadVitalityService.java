package com.citydt.service;

import com.citydt.model.dto.GeoJsonFeatureCollection;
import com.citydt.model.dto.RoadVitalityProperties;
import com.citydt.model.dto.VitalityAroundDto;
import com.fasterxml.jackson.databind.JsonNode;

public interface RoadVitalityService {

    GeoJsonFeatureCollection<JsonNode, RoadVitalityProperties> getRoadVitalityByBounds(
            Double minLng, Double minLat, Double maxLng, Double maxLat);

    VitalityAroundDto getRoadVitalityAround(Double lng, Double lat, Double radius);
}