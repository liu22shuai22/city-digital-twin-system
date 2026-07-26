package com.citydt.service.impl;

import com.citydt.mapper.BuildingMapper;
import com.citydt.model.dto.BuildingDetailDto;
import com.citydt.model.dto.BuildingQueryDto;
import com.citydt.model.dto.GeoJsonFeature;
import com.citydt.model.dto.GeoJsonFeatureCollection;
import com.citydt.model.dto.GeoJsonProperties;
import com.citydt.service.BuildingService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class BuildingServiceImpl implements BuildingService {

    @Autowired
    private BuildingMapper buildingMapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public GeoJsonFeatureCollection<JsonNode, GeoJsonProperties> getBuildingsByBounds(
            Double minLng, Double minLat, Double maxLng, Double maxLat) {
        List<BuildingQueryDto> buildings = buildingMapper.selectBuildingsByBounds(minLng, minLat, maxLng, maxLat);
        List<GeoJsonFeature<JsonNode, GeoJsonProperties>> features = new ArrayList<>();

        for (BuildingQueryDto building : buildings) {
            GeoJsonFeature<JsonNode, GeoJsonProperties> feature = new GeoJsonFeature<>();
            try {
                JsonNode geometry = objectMapper.readTree(building.getGeometry());
                feature.setGeometry(geometry);
            } catch (Exception e) {
                continue;
            }

            GeoJsonProperties properties = new GeoJsonProperties();
            properties.setId(building.getId());
            properties.setOsmId(building.getOsmId());
            properties.setName(building.getName());
            properties.setBuildingType(building.getBuildingType());
            properties.setHeight(building.getHeight());
            properties.setFloorCount(building.getFloorCount());
            properties.setArea(building.getArea());
            feature.setProperties(properties);

            features.add(feature);
        }

        return new GeoJsonFeatureCollection<>(features);
    }

    @Override
    public BuildingDetailDto getBuildingDetailById(Long id) {
        return buildingMapper.selectBuildingDetailById(id);
    }
}
