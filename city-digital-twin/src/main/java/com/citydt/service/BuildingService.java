package com.citydt.service;

import com.citydt.model.dto.BuildingDetailDto;
import com.citydt.model.dto.GeoJsonProperties;
import com.citydt.model.dto.GeoJsonFeatureCollection;
import com.fasterxml.jackson.databind.JsonNode;

public interface BuildingService {

    GeoJsonFeatureCollection<JsonNode, GeoJsonProperties> getBuildingsByBounds(
            Double minLng, Double minLat, Double maxLng, Double maxLat);

    BuildingDetailDto getBuildingDetailById(Long id);
}
