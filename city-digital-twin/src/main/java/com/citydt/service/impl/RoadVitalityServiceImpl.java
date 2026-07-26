package com.citydt.service.impl;

import com.citydt.mapper.PoiMapper;
import com.citydt.mapper.RoadVitalityMapper;
import com.citydt.mapper.StreetViewPointMapper;
import com.citydt.model.dto.*;
import com.citydt.service.RoadVitalityService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RoadVitalityServiceImpl implements RoadVitalityService {

    @Autowired
    private RoadVitalityMapper roadVitalityMapper;

    @Autowired
    private StreetViewPointMapper streetViewPointMapper;

    @Autowired
    private PoiMapper poiMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public GeoJsonFeatureCollection<JsonNode, RoadVitalityProperties> getRoadVitalityByBounds(
            Double minLng, Double minLat, Double maxLng, Double maxLat) {

        List<RoadVitalityDto> roadVitalityList = roadVitalityMapper.selectRoadVitalityByBounds(
                minLng, minLat, maxLng, maxLat);

        List<GeoJsonFeature<JsonNode, RoadVitalityProperties>> features = roadVitalityList.stream()
                .map(this::convertToFeature)
                .collect(Collectors.toList());

        return new GeoJsonFeatureCollection<>(features);
    }

    @Override
    public VitalityAroundDto getRoadVitalityAround(Double lng, Double lat, Double radius) {
        List<Map<String, Object>> points = streetViewPointMapper.selectPointsWithRoadInfoWithinRadius(lng, lat, radius);
        
        VitalityAroundDto result = new VitalityAroundDto();
        
        // 获取周边 POI 信息
        List<NearbyPoiDto> nearbyPois = poiMapper.selectNearbyPois(lng, lat, radius);
        result.setFacilityCount(nearbyPois.size());
        result.setNearbyFacilities(nearbyPois.stream().limit(5).map(poi -> {
            VitalityAroundDto.NearbyFacilityDto dto = new VitalityAroundDto.NearbyFacilityDto();
            dto.setName(poi.getName());
            dto.setCategory(poi.getCategory());
            dto.setDistance(Math.round(poi.getDistance()) + "m");
            return dto;
        }).collect(Collectors.toList()));

        if (points.isEmpty()) {
            result.setHasVitalityData(false);
            result.setVitalityScore(0.0);
            result.setStreetSampleCount(0);
            result.setComfortStreets(new ArrayList<>());
            
            // 查找最近的一个点（不受 radius 限制）
            List<Map<String, Object>> nearestPoints = streetViewPointMapper.selectPointsWithRoadInfoWithinRadius(lng, lat, 5000.0);
            if (!nearestPoints.isEmpty()) {
                Map<String, Object> nearest = nearestPoints.stream()
                        .min(Comparator.comparingDouble(p -> ((Number) p.get("distanceM")).doubleValue()))
                        .get();
                result.setNearestSampleDistanceM(((Number) nearest.get("distanceM")).doubleValue());
                result.setNearestSampleLng(((Number) nearest.get("lng")).doubleValue());
                result.setNearestSampleLat(((Number) nearest.get("lat")).doubleValue());
            }
            return result;
        }

        result.setHasVitalityData(true);
        result.setStreetSampleCount(points.size());

        double totalVitality = 0;
        double totalGreen = 0;
        List<VitalityAroundDto.ComfortStreetDto> comfortStreets = new ArrayList<>();

        for (Map<String, Object> p : points) {
            totalVitality += ((Number) p.get("vitalityScore")).doubleValue();
            totalGreen += ((Number) p.get("greenRatio")).doubleValue();

            if (comfortStreets.size() < 3) {
                VitalityAroundDto.ComfortStreetDto street = new VitalityAroundDto.ComfortStreetDto();
                street.setId(((Number) p.get("id")).longValue());
                street.setName((String) p.getOrDefault("roadName", "无名道路"));
                street.setVitalityScore(((Number) p.get("vitalityScore")).doubleValue());
                street.setGreenViewRate(((Number) p.get("greenRatio")).doubleValue() * 100);
                street.setLng(((Number) p.get("lng")).doubleValue());
                street.setLat(((Number) p.get("lat")).doubleValue());
                street.setDistanceM(((Number) p.get("distanceM")).doubleValue());
                comfortStreets.add(street);
            }
        }

        double avgVitality = totalVitality / points.size();
        double avgGreen = totalGreen / points.size();
        
        result.setVitalityScore(avgVitality);
        
        // 设置评价文本
        result.setGreenViewLabel(avgGreen > 0.25 ? "优" : (avgGreen > 0.15 ? "良" : "普"));
        result.setGreenViewDescription(String.format("区域平均绿视率 %.1f%%，%s", avgGreen * 100, 
                avgGreen > 0.25 ? "街道景观绿化极佳，视觉体验舒适。" : "绿化水平中等，仍有提升空间。"));
        result.setPopularityDescription(avgVitality > 70 ? "该区域活力极高，商业和人流聚集。" : "区域氛围安静，适合居住漫步。");
        result.setOverallSuggestion(avgVitality < 50 ? "建议增加公共设施或口袋公园以提升空间活力。" : "维持当前优良的空间品质，持续优化步行细节。");

        // 查找最近点
        Map<String, Object> nearest = points.stream()
                .min(Comparator.comparingDouble(p -> ((Number) p.get("distanceM")).doubleValue()))
                .get();
        result.setNearestSampleDistanceM(((Number) nearest.get("distanceM")).doubleValue());
        result.setNearestSampleLng(((Number) nearest.get("lng")).doubleValue());
        result.setNearestSampleLat(((Number) nearest.get("lat")).doubleValue());
        
        result.setComfortStreets(comfortStreets);

        return result;
    }

    private GeoJsonFeature<JsonNode, RoadVitalityProperties> convertToFeature(RoadVitalityDto dto) {
        JsonNode geometry;
        try {
            geometry = objectMapper.readTree(dto.getGeometry());
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to parse geometry JSON", e);
        }

        RoadVitalityProperties properties = new RoadVitalityProperties();
        properties.setRoad_id(dto.getRoad_id());
        properties.setRoad_name(dto.getRoad_name());
        properties.setVitality_score(dto.getVitality_score() != null ? dto.getVitality_score().intValue() : 0);
        properties.setGreen_ratio(dto.getGreen_ratio());
        properties.setColor(dto.getColor());

        return new GeoJsonFeature<>("Feature", geometry, properties);
    }
}
