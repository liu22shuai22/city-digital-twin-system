package com.citydt.service.impl;

import com.citydt.mapper.RoadMapper;
import com.citydt.model.dto.GeoJsonFeature;
import com.citydt.model.dto.GeoJsonFeatureCollection;
import com.citydt.model.dto.RoadGeoJsonProperties;
import com.citydt.model.dto.RoadQueryDto;
import com.citydt.service.RoadService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RoadServiceImpl implements RoadService {

    @Autowired
    private RoadMapper roadMapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public GeoJsonFeatureCollection<JsonNode, RoadGeoJsonProperties> getRoadsByBounds(
            Double minLng, Double minLat, Double maxLng, Double maxLat) {
        List<RoadQueryDto> roads = roadMapper.selectRoadsByBounds(minLng, minLat, maxLng, maxLat);
        List<GeoJsonFeature<JsonNode, RoadGeoJsonProperties>> features = new ArrayList<>();

        for (RoadQueryDto road : roads) {
            GeoJsonFeature<JsonNode, RoadGeoJsonProperties> feature = new GeoJsonFeature<>();
            try {
                JsonNode geometry = objectMapper.readTree(road.getGeometry());
                feature.setGeometry(geometry);
            } catch (Exception e) {
                continue;
            }

            RoadGeoJsonProperties properties = new RoadGeoJsonProperties();
            properties.setId(road.getId());
            properties.setOsmId(road.getOsmId());
            properties.setName(road.getName());
            properties.setRoadType(road.getRoadType());
            properties.setOneway(road.getOneway());
            properties.setLanes(road.getLanes());
            properties.setMaxspeed(road.getMaxspeed());
            properties.setWidth(road.getWidth());
            properties.setLength(road.getLength());
            feature.setProperties(properties);

            features.add(feature);
        }

        return new GeoJsonFeatureCollection<>(features);
    }

    @Override
    public byte[] getRoadsMvt(int z, int x, int y) {
        return roadMapper.selectRoadsMvt(z, x, y);
    }
}
