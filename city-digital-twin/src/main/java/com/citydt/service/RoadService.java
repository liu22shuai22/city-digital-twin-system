package com.citydt.service;

import com.citydt.model.dto.GeoJsonFeatureCollection;
import com.citydt.model.dto.RoadGeoJsonProperties;
import com.fasterxml.jackson.databind.JsonNode;

public interface RoadService {

    GeoJsonFeatureCollection<JsonNode, RoadGeoJsonProperties> getRoadsByBounds(
            Double minLng, Double minLat, Double maxLng, Double maxLat);

    byte[] getRoadsMvt(int z, int x, int y);
}
