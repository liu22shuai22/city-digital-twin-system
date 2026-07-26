package com.citydt.service.impl;

import com.citydt.mapper.ScenarioModificationMapper;
import com.citydt.mapper.ScenarioStreetviewSnapshotMapper;
import com.citydt.mapper.SimulationScenarioMapper;
import com.citydt.mapper.StreetViewPointMapper;
import com.citydt.model.dto.CreateScenarioDto;
import com.citydt.model.dto.GeoJsonFeature;
import com.citydt.model.dto.GeoJsonFeatureCollection;
import com.citydt.model.dto.ModificationDto;
import com.citydt.model.dto.ModificationResultDto;
import com.citydt.model.dto.ScenarioDto;
import com.citydt.model.dto.SimulationPointPropertiesDto;
import com.citydt.model.dto.SimulationScenarioDetailDto;
import com.citydt.model.dto.SimulationResultDto;
import com.citydt.model.entity.ScenarioStreetviewSnapshot;
import com.citydt.model.entity.SimulationScenario;
import com.citydt.model.entity.StreetViewPoint;
import com.citydt.service.LogService;
import com.citydt.service.SimulationService;
import com.citydt.util.GeometrySupport;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class SimulationServiceImpl implements SimulationService {

    private static final float GREEN_RATIO_INCREMENT = 0.05f;
    private static final float GREEN_WEIGHT = 0.30f;
    private static final float OPENNESS_WEIGHT = 0.15f;
    private static final float POI_MIX_WEIGHT = 0.20f;
    private static final float SIGN_WEIGHT = 0.20f;
    private static final float ENCLOSURE_WEIGHT = 0.15f;

    @Autowired
    private SimulationScenarioMapper scenarioMapper;

    @Autowired
    private StreetViewPointMapper streetViewPointMapper;

    @Autowired
    private ScenarioStreetviewSnapshotMapper snapshotMapper;

    @Autowired
    private ScenarioModificationMapper modificationMapper;

    @Autowired
    private LogService logService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    @Transactional
    public SimulationResultDto modifyScenario(Long scenarioId, ModificationDto dto) {
        SimulationScenario scenario = scenarioMapper.selectScenarioById(scenarioId);
        if (scenario == null) {
            throw new IllegalArgumentException("未找到对应方案: " + scenarioId);
        }
        validateModification(dto);

        String actionType = normalizeActionType(dto.getActionType());
        double radius = dto.getRadius() != null ? dto.getRadius() : 100D;
        List<StreetViewPoint> affectedPoints = streetViewPointMapper.selectPointsWithinRadius(
                dto.getLng(), dto.getLat(), radius);

        modificationMapper.insertModification(
                scenarioId,
                actionType,
                buildPointWkt(dto.getLng(), dto.getLat()),
                toJson(dto.getParams()),
                "微更新改造动作: " + actionType);

        List<ModificationResultDto> results = new ArrayList<>();
        if (affectedPoints.isEmpty()) {
            return buildEmptyResult(scenario, actionType);
        }

        for (StreetViewPoint point : affectedPoints) {
            SimulationMetrics currentMetrics = resolveCurrentMetrics(scenarioId, point);
            SimulationMetrics updatedMetrics = applyAction(actionType, currentMetrics, dto.getParams());
            updatedMetrics.vitalityScore = calculateVitalityScore(
                    updatedMetrics.greenRatio,
                    updatedMetrics.openness,
                    updatedMetrics.enclosure,
                    updatedMetrics.poiMix,
                    updatedMetrics.signDensity);

            persistSnapshot(scenarioId, point.getId(), point.getGeom(), updatedMetrics);
            results.add(buildModificationResult(point, actionType, currentMetrics, updatedMetrics));
        }

        GeoJsonFeatureCollection<JsonNode, SimulationPointPropertiesDto> affectedGeoJson =
                buildAffectedPointsGeoJson(scenarioId, actionType, results);
        messagingTemplate.convertAndSend("/topic/simulation/" + scenarioId, affectedGeoJson);

        SimulationResultDto resultDto = new SimulationResultDto();
        resultDto.setScenarioId(scenarioId);
        resultDto.setScenarioName(scenario.getName());
        resultDto.setActionType(actionType);
        resultDto.setAffectedPointsCount(results.size());
        resultDto.setAffectedPoints(results);
        resultDto.setAffectedPointsGeoJson(affectedGeoJson);
        resultDto.setMessage(String.format(Locale.ROOT,
                "动作 %s 已应用，影响 %d 个采样点。", actionType, results.size()));
        return resultDto;
    }

    @Override
    public List<ScenarioDto> getAllScenarios() {
        List<SimulationScenario> scenarios = scenarioMapper.selectAllScenarios();
        List<ScenarioDto> dtos = new ArrayList<>();
        for (SimulationScenario scenario : scenarios) {
            dtos.add(convertToDto(scenario));
        }
        return dtos;
    }

    @Override
    public ScenarioDto createScenario(CreateScenarioDto dto) {
        if (dto == null || dto.getName() == null || dto.getName().isBlank()) {
            throw new IllegalArgumentException("方案名称不能为空");
        }

        SimulationScenario scenario = new SimulationScenario();
        scenario.setName(dto.getName().trim());
        scenario.setDescription(dto.getDescription());
        scenario.setIsBaseline(dto.getIsBaseline() != null ? dto.getIsBaseline() : 0);
        scenarioMapper.insert(scenario);

        // 获取当前登录管理员用户名
        String adminUser = "system";
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof com.citydt.model.entity.User user) {
            adminUser = user.getNickname() != null ? user.getNickname() : user.getUsername();
        }

        logService.logOperation(adminUser, "CREATE_SCENARIO", "simulation_scenario", scenario.getId(),
                "创建新推演方案: " + scenario.getName());

        return convertToDto(scenario);
    }

    @Override
    public ScenarioDto getScenarioById(Long id) {
        SimulationScenario scenario = scenarioMapper.selectScenarioById(id);
        return scenario == null ? null : convertToDto(scenario);
    }

    @Override
    public GeoJsonFeatureCollection<JsonNode, SimulationPointPropertiesDto> getScenarioSnapshotGeoJson(Long scenarioId) {
        SimulationScenario scenario = scenarioMapper.selectScenarioById(scenarioId);
        if (scenario == null) {
            throw new IllegalArgumentException("未找到对应方案: " + scenarioId);
        }

        List<ScenarioStreetviewSnapshot> snapshots = snapshotMapper.selectSnapshotsByScenarioId(scenarioId);
        List<GeoJsonFeature<JsonNode, SimulationPointPropertiesDto>> features = new ArrayList<>();
        for (ScenarioStreetviewSnapshot snapshot : snapshots) {
            JsonNode geometry = toGeoJsonGeometry(snapshot.getGeom());
            if (geometry == null) {
                continue;
            }

            SimulationPointPropertiesDto properties = new SimulationPointPropertiesDto();
            properties.setScenarioId(scenarioId);
            properties.setPointId(snapshot.getPointId());
            properties.setActionType("snapshot");
            properties.setGreenRatio(snapshot.getGreenRatio());
            properties.setOpenness(snapshot.getOpenness());
            properties.setEnclosure(snapshot.getEnclosure());
            properties.setPoiMix(snapshot.getPoiMix());
            properties.setVitalityScore(snapshot.getVitalityScore());

            GeoJsonFeature<JsonNode, SimulationPointPropertiesDto> feature = new GeoJsonFeature<>();
            feature.setGeometry(geometry);
            feature.setProperties(properties);
            features.add(feature);
        }
        return new GeoJsonFeatureCollection<>(features);
    }

    @Override
    public SimulationScenarioDetailDto getScenarioDetail(Long scenarioId) {
        SimulationScenario scenario = scenarioMapper.selectScenarioById(scenarioId);
        if (scenario == null) {
            throw new IllegalArgumentException("未找到对应方案: " + scenarioId);
        }

        SimulationScenarioDetailDto detailDto = new SimulationScenarioDetailDto();
        detailDto.setScenario(convertToDto(scenario));
        detailDto.setSnapshotGeoJson(getScenarioSnapshotGeoJson(scenarioId));
        return detailDto;
    }

    private void validateModification(ModificationDto dto) {
        if (dto == null) {
            throw new IllegalArgumentException("改造动作不能为空");
        }
        if (dto.getLng() == null || dto.getLat() == null) {
            throw new IllegalArgumentException("改造动作坐标不能为空");
        }
        if (dto.getActionType() == null || dto.getActionType().isBlank()) {
            throw new IllegalArgumentException("actionType 不能为空");
        }
    }

    private String normalizeActionType(String actionType) {
        String normalized = actionType.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "plant_tree", "widen_sidewalk", "add_park", "add_bench", "remove_barrier" -> normalized;
            default -> throw new IllegalArgumentException("不支持的改造动作: " + actionType);
        };
    }

    private SimulationMetrics resolveCurrentMetrics(Long scenarioId, StreetViewPoint point) {
        ScenarioStreetviewSnapshot latestSnapshot = snapshotMapper.selectLatestSnapshot(scenarioId, point.getId());
        SimulationMetrics metrics = new SimulationMetrics();
        metrics.greenRatio = latestSnapshot != null ? defaultFloat(latestSnapshot.getGreenRatio())
                : defaultFloat(point.getGreenRatio());
        metrics.openness = latestSnapshot != null ? defaultFloat(latestSnapshot.getOpenness())
                : defaultFloat(point.getOpenness());
        metrics.enclosure = latestSnapshot != null ? defaultFloat(latestSnapshot.getEnclosure())
                : defaultFloat(point.getEnclosure());
        metrics.poiMix = latestSnapshot != null ? defaultFloat(latestSnapshot.getPoiMix())
                : defaultFloat(point.getPoiMix());
        metrics.signDensity = defaultFloat(point.getSignDensity());
        metrics.vitalityScore = latestSnapshot != null ? defaultFloat(latestSnapshot.getVitalityScore())
                : defaultFloat(point.getVitalityScore());
        return metrics;
    }

    private SimulationMetrics applyAction(String actionType, SimulationMetrics currentMetrics,
                                          Map<String, Object> params) {
        SimulationMetrics updated = currentMetrics.copy();
        float factor = extractFactor(params, "delta", 1F);

        switch (actionType) {
            case "plant_tree" -> updated.greenRatio = capUpper(currentMetrics.greenRatio + GREEN_RATIO_INCREMENT * factor);
            case "widen_sidewalk" -> updated.openness = capUpper(currentMetrics.openness + 0.05f * factor);
            case "add_park" -> updated.greenRatio = capUpper(currentMetrics.greenRatio + 0.10f * factor);
            case "add_bench" -> updated.poiMix = capUpper(currentMetrics.poiMix + 0.03f * factor);
            case "remove_barrier" -> updated.enclosure = capLower(currentMetrics.enclosure - 0.05f * factor);
            default -> throw new IllegalArgumentException("不支持的改造动作: " + actionType);
        }
        return updated;
    }

    private void persistSnapshot(Long scenarioId, Long pointId, String geomWkt, SimulationMetrics metrics) {
        ScenarioStreetviewSnapshot existing = snapshotMapper.selectLatestSnapshot(scenarioId, pointId);
        if (existing == null) {
            snapshotMapper.insertSnapshot(
                    scenarioId,
                    pointId,
                    geomWkt,
                    metrics.greenRatio,
                    metrics.openness,
                    metrics.enclosure,
                    metrics.poiMix,
                    metrics.vitalityScore);
            return;
        }

        snapshotMapper.updateSnapshot(
                existing.getId(),
                geomWkt,
                metrics.greenRatio,
                metrics.openness,
                metrics.enclosure,
                metrics.poiMix,
                metrics.vitalityScore);
    }

    private ModificationResultDto buildModificationResult(StreetViewPoint point, String actionType,
                                                          SimulationMetrics currentMetrics,
                                                          SimulationMetrics updatedMetrics) {
        ModificationResultDto resultDto = new ModificationResultDto();
        resultDto.setPointId(point.getId());
        resultDto.setGeometry(point.getGeom());
        resultDto.setActionType(actionType);
        resultDto.setOldGreenRatio(currentMetrics.greenRatio);
        resultDto.setNewGreenRatio(updatedMetrics.greenRatio);
        resultDto.setOldOpenness(currentMetrics.openness);
        resultDto.setNewOpenness(updatedMetrics.openness);
        resultDto.setOldEnclosure(currentMetrics.enclosure);
        resultDto.setNewEnclosure(updatedMetrics.enclosure);
        resultDto.setOldPoiMix(currentMetrics.poiMix);
        resultDto.setNewPoiMix(updatedMetrics.poiMix);
        resultDto.setOldSignDensity(currentMetrics.signDensity);
        resultDto.setNewSignDensity(updatedMetrics.signDensity);
        resultDto.setOldVitalityScore(currentMetrics.vitalityScore);
        resultDto.setNewVitalityScore(updatedMetrics.vitalityScore);
        return resultDto;
    }

    private float calculateVitalityScore(Float greenRatio, Float openness,
                                         Float enclosure, Float poiMix, Float signDensity) {
        float green = defaultFloat(greenRatio);
        float open = defaultFloat(openness);
        float enc = defaultFloat(enclosure);
        float poi = defaultFloat(poiMix);
        float sign = defaultFloat(signDensity);
        return green * GREEN_WEIGHT
                + open * OPENNESS_WEIGHT
                + enc * ENCLOSURE_WEIGHT
                + poi * POI_MIX_WEIGHT
                + sign * SIGN_WEIGHT;
    }

    private GeoJsonFeatureCollection<JsonNode, SimulationPointPropertiesDto> buildAffectedPointsGeoJson(
            Long scenarioId, String actionType, List<ModificationResultDto> results) {
        List<GeoJsonFeature<JsonNode, SimulationPointPropertiesDto>> features = new ArrayList<>();
        for (ModificationResultDto result : results) {
            JsonNode geometry = toGeoJsonGeometry(result.getGeometry());
            if (geometry == null) {
                continue;
            }

            SimulationPointPropertiesDto properties = new SimulationPointPropertiesDto();
            properties.setScenarioId(scenarioId);
            properties.setPointId(result.getPointId());
            properties.setActionType(actionType);
            properties.setGreenRatio(result.getNewGreenRatio());
            properties.setOpenness(result.getNewOpenness());
            properties.setEnclosure(result.getNewEnclosure());
            properties.setPoiMix(result.getNewPoiMix());
            properties.setSignDensity(result.getNewSignDensity());
            properties.setVitalityScore(result.getNewVitalityScore());

            GeoJsonFeature<JsonNode, SimulationPointPropertiesDto> feature = new GeoJsonFeature<>();
            feature.setGeometry(geometry);
            feature.setProperties(properties);
            features.add(feature);
        }
        return new GeoJsonFeatureCollection<>(features);
    }

    private JsonNode toGeoJsonGeometry(String geomWkt) {
        Geometry geometry = GeometrySupport.readWgs84Geometry(geomWkt);
        if (geometry == null || geometry.isEmpty()) {
            return null;
        }

        ObjectNode geometryNode = objectMapper.createObjectNode();
        if (geometry instanceof Point point) {
            geometryNode.put("type", "Point");
            geometryNode.set("coordinates", toPosition(point.getCoordinate()));
            return geometryNode;
        }
        if (geometry instanceof LineString lineString) {
            geometryNode.put("type", "LineString");
            geometryNode.set("coordinates", toPositions(lineString.getCoordinates()));
            return geometryNode;
        }
        if (geometry instanceof Polygon polygon) {
            geometryNode.put("type", "Polygon");
            ArrayNode rings = objectMapper.createArrayNode();
            rings.add(toPositions(polygon.getExteriorRing().getCoordinates()));
            geometryNode.set("coordinates", rings);
            return geometryNode;
        }

        return null;
    }

    private ArrayNode toPosition(Coordinate coordinate) {
        ArrayNode node = objectMapper.createArrayNode();
        node.add(coordinate.x);
        node.add(coordinate.y);
        return node;
    }

    private ArrayNode toPositions(Coordinate[] coordinates) {
        ArrayNode node = objectMapper.createArrayNode();
        for (Coordinate coordinate : coordinates) {
            node.add(toPosition(coordinate));
        }
        return node;
    }

    private String toJson(Map<String, Object> params) {
        if (params == null || params.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(params);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("params 不是合法 JSON");
        }
    }

    private String buildPointWkt(Double lng, Double lat) {
        return "POINT(" + lng + " " + lat + ")";
    }

    private SimulationResultDto buildEmptyResult(SimulationScenario scenario, String actionType) {
        SimulationResultDto resultDto = new SimulationResultDto();
        resultDto.setScenarioId(scenario.getId());
        resultDto.setScenarioName(scenario.getName());
        resultDto.setActionType(actionType);
        resultDto.setAffectedPointsCount(0);
        resultDto.setAffectedPoints(new ArrayList<>());
        resultDto.setMessage(String.format(Locale.ROOT, "动作 %s 已应用，但周边 100m 内无采样点，未产生影响。", actionType));
        return resultDto;
    }

    private float extractFactor(Map<String, Object> params, String key, float defaultValue) {
        if (params == null || !params.containsKey(key) || params.get(key) == null) {
            return defaultValue;
        }
        Object value = params.get(key);
        if (value instanceof Number number) {
            return number.floatValue();
        }
        return defaultValue;
    }

    private float defaultFloat(Float value) {
        return value == null ? 0F : value;
    }

    private float capUpper(float value) {
        return Math.min(1F, value);
    }

    private float capLower(float value) {
        return Math.max(0F, value);
    }

    private ScenarioDto convertToDto(SimulationScenario scenario) {
        ScenarioDto dto = new ScenarioDto();
        dto.setId(scenario.getId());
        dto.setName(scenario.getName());
        dto.setDescription(scenario.getDescription());
        dto.setIsBaseline(scenario.getIsBaseline());
        dto.setCreatedAt(scenario.getCreatedAt());
        dto.setUpdatedAt(scenario.getUpdatedAt());
        return dto;
    }

    private static class SimulationMetrics {
        private Float greenRatio;
        private Float openness;
        private Float enclosure;
        private Float poiMix;
        private Float signDensity;
        private Float vitalityScore;

        private SimulationMetrics copy() {
            SimulationMetrics copy = new SimulationMetrics();
            copy.greenRatio = greenRatio;
            copy.openness = openness;
            copy.enclosure = enclosure;
            copy.poiMix = poiMix;
            copy.signDensity = signDensity;
            copy.vitalityScore = vitalityScore;
            return copy;
        }
    }
}
