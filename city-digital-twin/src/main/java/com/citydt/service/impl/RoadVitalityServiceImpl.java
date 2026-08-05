package com.citydt.service.impl;

import com.citydt.mapper.PoiMapper;
import com.citydt.mapper.RoadVitalityMapper;
import com.citydt.mapper.StreetViewPointMapper;
import com.citydt.model.dto.*;
import com.citydt.service.RoadVitalityService;
import com.citydt.util.VitalityScoreNormalizer;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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

        List<Float> rawScores = roadVitalityList.stream()
                .map(RoadVitalityDto::getVitality_score)
                .collect(Collectors.toList());
        boolean legacyScale = VitalityScoreNormalizer.isLegacyUnitScale(rawScores);

        for (RoadVitalityDto dto : roadVitalityList) {
            if (dto.getVitality_score() != null) {
                dto.setVitality_score((float) VitalityScoreNormalizer.toHundredScale(
                        dto.getVitality_score(), legacyScale));
            }
        }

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

            // 全局最近街景点（不限 5km，便于异地 GPS 跳转到演示数据区）
            NearestSamplePointDto nearest = streetViewPointMapper.selectNearestPoint(lng, lat);
            if (nearest != null && nearest.getLng() != null && nearest.getLat() != null) {
                result.setNearestSampleDistanceM(nearest.getDistanceM());
                result.setNearestSampleLng(nearest.getLng());
                result.setNearestSampleLat(nearest.getLat());
            }
            return result;
        }

        result.setHasVitalityData(true);
        result.setStreetSampleCount(points.size());

        List<Double> rawScores = points.stream()
                .map(p -> ((Number) p.get("vitalityScore")).doubleValue())
                .collect(Collectors.toList());
        boolean legacyScale = VitalityScoreNormalizer.isLegacyUnitScale(rawScores);

        double totalVitality = 0;
        double totalGreen = 0;

        for (Map<String, Object> p : points) {
            double score = VitalityScoreNormalizer.toHundredScale(
                    ((Number) p.get("vitalityScore")).doubleValue(), legacyScale);
            totalVitality += score;
            totalGreen += ((Number) p.get("greenRatio")).doubleValue();
        }

        double avgVitality = Math.round((totalVitality / points.size()) * 10.0) / 10.0;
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
        
        result.setComfortStreets(buildComfortStreets(points, legacyScale));

        return result;
    }

    /**
     * 按道路聚合附近采样点，避免多条「无名道路」重复；绿视率四舍五入到 1 位小数。
     */
    private List<VitalityAroundDto.ComfortStreetDto> buildComfortStreets(
            List<Map<String, Object>> points, boolean legacyScale) {
        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> p : points) {
            grouped.computeIfAbsent(comfortGroupKey(p), k -> new ArrayList<>()).add(p);
        }

        List<VitalityAroundDto.ComfortStreetDto> streets = new ArrayList<>();
        for (List<Map<String, Object>> group : grouped.values()) {
            double sumScore = 0;
            double sumGreen = 0;
            Map<String, Object> nearestInGroup = group.get(0);
            double nearestDist = Double.MAX_VALUE;

            for (Map<String, Object> p : group) {
                sumScore += VitalityScoreNormalizer.toHundredScale(
                        ((Number) p.get("vitalityScore")).doubleValue(), legacyScale);
                sumGreen += ((Number) p.get("greenRatio")).doubleValue();
                double dist = ((Number) p.get("distanceM")).doubleValue();
                if (dist < nearestDist) {
                    nearestDist = dist;
                    nearestInGroup = p;
                }
            }

            int n = group.size();
            VitalityAroundDto.ComfortStreetDto street = new VitalityAroundDto.ComfortStreetDto();
            street.setId(((Number) nearestInGroup.get("id")).longValue());
            street.setName(resolveRoadName(nearestInGroup, nearestDist));
            street.setVitalityScore(Math.round((sumScore / n) * 10.0) / 10.0);
            // 避免 0.3*100 = 30.000001… 的浮点噪音
            street.setGreenViewRate(Math.round((sumGreen / n) * 1000.0) / 10.0);
            street.setLng(((Number) nearestInGroup.get("lng")).doubleValue());
            street.setLat(((Number) nearestInGroup.get("lat")).doubleValue());
            street.setDistanceM(Math.round(nearestDist * 10.0) / 10.0);
            streets.add(street);
        }

        return streets.stream()
                .sorted(Comparator.comparingDouble(VitalityAroundDto.ComfortStreetDto::getVitalityScore).reversed())
                .limit(3)
                .collect(Collectors.toList());
    }

    private static String comfortGroupKey(Map<String, Object> point) {
        Object roadId = point.get("roadId");
        if (roadId instanceof Number && ((Number) roadId).longValue() > 0) {
            return "road:" + ((Number) roadId).longValue();
        }
        String roadName = stringOrNull(point.get("roadName"));
        if (roadName != null && !roadName.isBlank()) {
            return "name:" + roadName.trim();
        }
        // 无道路关联时按采样点各自成组，避免全部挤进「无名道路」
        Object id = point.get("id");
        return "point:" + (id != null ? id.toString() : Objects.hashCode(point));
    }

    private static String resolveRoadName(Map<String, Object> point, double distanceM) {
        String roadName = stringOrNull(point.get("roadName"));
        if (roadName != null && !roadName.isBlank()) {
            return roadName.trim();
        }
        int meters = (int) Math.round(distanceM);
        if (meters <= 0) {
            return "附近街景采样点";
        }
        return "附近街景采样点 · " + meters + "m";
    }

    private static final List<String> PLACEHOLDER_ROAD_NAMES = List.of(
            "无名道路", "无名街道", "未知道路", "未命名道路", "未命名街道"
    );

    private static String stringOrNull(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty() || "null".equalsIgnoreCase(text)) {
            return null;
        }
        for (String placeholder : PLACEHOLDER_ROAD_NAMES) {
            if (placeholder.equals(text)) {
                return null;
            }
        }
        return text;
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
