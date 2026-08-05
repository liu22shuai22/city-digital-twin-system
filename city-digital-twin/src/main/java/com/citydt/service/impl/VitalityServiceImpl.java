package com.citydt.service.impl;

import com.baomidou.mybatisplus.extension.toolkit.Db;
import com.citydt.mapper.SysConfigMapper;
import com.citydt.mapper.VitalityMapper;
import com.citydt.model.dto.StreetViewPointDto;
import com.citydt.model.dto.VitalityMapDto;
import com.citydt.model.dto.VitalityWeightConfig;
import com.citydt.model.entity.StreetViewPoint;
import com.citydt.service.VitalityService;
import com.citydt.util.VitalityScoreNormalizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class VitalityServiceImpl implements VitalityService {

    private static final String KEY_GREEN_RATIO = "vitality.weight.green";
    private static final String KEY_OPENNESS = "vitality.weight.openness";
    private static final String KEY_POI_MIX = "vitality.weight.poi_mix";
    private static final String KEY_SIGN_DENSITY = "vitality.weight.sign";
    private static final String KEY_ENCLOSURE = "vitality.weight.enclosure";

    @Autowired
    private VitalityMapper vitalityMapper;

    @Autowired
    private SysConfigMapper sysConfigMapper;

    @Override
    public List<VitalityMapDto> getVitalityMapData(Double minLng, Double minLat, Double maxLng, Double maxLat) {
        String bboxWkt = buildBboxWkt(minLng, minLat, maxLng, maxLat);
        // Ensure map aggregation uses up-to-date vitality scores for the current area.
        getVitalityByBbox(bboxWkt);

        List<VitalityMapDto> vitalityData = tryGetFromView(bboxWkt);
        if (vitalityData != null && !vitalityData.isEmpty()) {
            return vitalityData;
        }

        vitalityData = vitalityMapper.selectVitalityByBbox(bboxWkt);
        for (VitalityMapDto dto : vitalityData) {
            dto.setColor(VitalityMapDto.getColorByScore(dto.getVitalityScore()));
        }
        return vitalityData;
    }

    private List<VitalityMapDto> tryGetFromView(String bboxWkt) {
        try {
            List<VitalityMapDto> viewData = vitalityMapper.selectVitalityFromView(bboxWkt);
            if (viewData != null && !viewData.isEmpty()) {
                for (VitalityMapDto dto : viewData) {
                    dto.setColor(VitalityMapDto.getColorByScore(dto.getVitalityScore()));
                }
                return viewData;
            }
        } catch (Exception e) {
        }
        return null;
    }

    @Override
    @Transactional
    public List<StreetViewPointDto> getVitalityByBbox(String bboxWkt) {
        List<StreetViewPointDto> points = vitalityMapper.selectByBbox(bboxWkt);

        List<Float> existingScores = points.stream()
                .map(StreetViewPointDto::getVitalityScore)
                .filter(Objects::nonNull)
                .filter(s -> s > 0)
                .collect(Collectors.toList());
        boolean legacyScale = VitalityScoreNormalizer.isLegacyUnitScale(existingScores);

        VitalityWeightConfig weights = getWeightConfig();
        if (!weights.isValid()) {
            if (legacyScale) {
                persistNormalizedScores(points, true);
            }
            return points;
        }

        double totalWeight = weights.getTotalWeight();
        double w1 = weights.getGreenRatio() / totalWeight;
        double w2 = weights.getOpenness() / totalWeight;
        double w3 = weights.getPoiMix() / totalWeight;
        double w4 = weights.getSignDensity() / totalWeight;
        double w5 = weights.getEnclosure() / totalWeight;

        List<StreetViewPoint> toUpdate = new ArrayList<>();
        for (StreetViewPointDto point : points) {
            Float current = point.getVitalityScore();
            if (current == null || current == 0) {
                double vitality = calculateVitality(point, w1, w2, w3, w4, w5);
                point.setVitalityScore((float) vitality);

                StreetViewPoint entity = new StreetViewPoint();
                entity.setId(point.getId());
                entity.setVitalityScore((float) vitality);
                entity.setProcessedAt(LocalDateTime.now());
                toUpdate.add(entity);
            } else if (legacyScale) {
                float normalized = (float) VitalityScoreNormalizer.toHundredScale(current, true);
                point.setVitalityScore(normalized);
                StreetViewPoint entity = new StreetViewPoint();
                entity.setId(point.getId());
                entity.setVitalityScore(normalized);
                entity.setProcessedAt(LocalDateTime.now());
                toUpdate.add(entity);
            }
        }

        if (!toUpdate.isEmpty()) {
            Db.updateBatchById(toUpdate);
        }

        return points;
    }

    private void persistNormalizedScores(List<StreetViewPointDto> points, boolean legacyScale) {
        List<StreetViewPoint> toUpdate = new ArrayList<>();
        for (StreetViewPointDto point : points) {
            if (point.getVitalityScore() == null) {
                continue;
            }
            float normalized = (float) VitalityScoreNormalizer.toHundredScale(
                    point.getVitalityScore(), legacyScale);
            point.setVitalityScore(normalized);
            StreetViewPoint entity = new StreetViewPoint();
            entity.setId(point.getId());
            entity.setVitalityScore(normalized);
            entity.setProcessedAt(LocalDateTime.now());
            toUpdate.add(entity);
        }
        if (!toUpdate.isEmpty()) {
            Db.updateBatchById(toUpdate);
        }
    }

    private double calculateVitality(StreetViewPointDto point, double w1, double w2, double w3, double w4, double w5) {
        double g = normalizeValue(point.getGreenRatio());
        double o = normalizeValue(point.getOpenness());
        double p = normalizeValue(point.getPoiMix());
        double s = normalizeValue(point.getSignDensity());
        double e = normalizeValue(point.getEnclosure());

        double vitality = w1 * g + w2 * o + w3 * p + w4 * s + w5 * e;
        return Math.min(100, Math.max(0, vitality));
    }

    private double normalizeValue(Float value) {
        if (value == null) {
            return 0;
        }
        return Math.min(100, Math.max(0, value * 100));
    }

    private VitalityWeightConfig getWeightConfig() {
        VitalityWeightConfig config = new VitalityWeightConfig();

        String greenRatioStr = sysConfigMapper.getConfigValue(KEY_GREEN_RATIO);
        String opennessStr = sysConfigMapper.getConfigValue(KEY_OPENNESS);
        String poiMixStr = sysConfigMapper.getConfigValue(KEY_POI_MIX);
        String signDensityStr = sysConfigMapper.getConfigValue(KEY_SIGN_DENSITY);
        String enclosureStr = sysConfigMapper.getConfigValue(KEY_ENCLOSURE);

        config.setGreenRatio(parseDouble(greenRatioStr));
        config.setOpenness(parseDouble(opennessStr));
        config.setPoiMix(parseDouble(poiMixStr));
        config.setSignDensity(parseDouble(signDensityStr));
        config.setEnclosure(parseDouble(enclosureStr));

        return config;
    }

    private Double parseDouble(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String buildBboxWkt(Double minLng, Double minLat, Double maxLng, Double maxLat) {
        return String.format("POLYGON((%f %f, %f %f, %f %f, %f %f, %f %f))",
                minLng, minLat, maxLng, minLat, maxLng, maxLat, minLng, maxLat, minLng, minLat);
    }
}
