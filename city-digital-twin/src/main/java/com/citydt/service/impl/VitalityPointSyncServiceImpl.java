package com.citydt.service.impl;

import com.citydt.mapper.StreetViewPointMapper;
import com.citydt.model.dto.ImageAnalysisResultDto;
import com.citydt.model.entity.CitizenStreetPhoto;
import com.citydt.service.VitalityPointSyncService;
import com.citydt.util.VitalityScoreNormalizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VitalityPointSyncServiceImpl implements VitalityPointSyncService {

    private static final Logger log = LoggerFactory.getLogger(VitalityPointSyncServiceImpl.class);

    /** 同位置重复上传合并阈值（米） */
    private static final double UPSERT_RADIUS_METERS = 25.0;

    private final StreetViewPointMapper streetViewPointMapper;

    public VitalityPointSyncServiceImpl(StreetViewPointMapper streetViewPointMapper) {
        this.streetViewPointMapper = streetViewPointMapper;
    }

    @Override
    @Transactional
    public void upsertFromCitizenPhoto(CitizenStreetPhoto photo, ImageAnalysisResultDto analysis) {
        if (photo == null || analysis == null || !analysis.isSuccess()) {
            return;
        }
        if (photo.getLng() == null || photo.getLat() == null) {
            log.warn("市民街景缺少坐标，跳过活力回流 photoId={}", photo.getId());
            return;
        }

        float green = nullToZero(analysis.getGreenRatio());
        float openness = nullToZero(analysis.getOpenness());
        float enclosure = nullToZero(analysis.getEnclosure());
        // UGC 暂无周边 POI/签到，给温和默认值；签到热度略抬高表示有市民贡献
        float poiMix = 0.35f;
        float signDensity = 0.45f;
        float vitalityScore = resolveVitalityScore(analysis, green, openness, enclosure, poiMix, signDensity);

        Long nearestId = streetViewPointMapper.selectNearestIdWithinRadius(
                photo.getLng(), photo.getLat(), UPSERT_RADIUS_METERS);

        if (nearestId != null) {
            streetViewPointMapper.updateMetricsById(
                    nearestId,
                    photo.getLng(),
                    photo.getLat(),
                    green,
                    openness,
                    enclosure,
                    poiMix,
                    signDensity,
                    vitalityScore,
                    photo.getImageUrl()
            );
            log.info("市民街景回流更新街景点 id={} photoId={} score={}",
                    nearestId, photo.getId(), vitalityScore);
        } else {
            streetViewPointMapper.insertCitizenSample(
                    photo.getLng(),
                    photo.getLat(),
                    green,
                    openness,
                    enclosure,
                    poiMix,
                    signDensity,
                    vitalityScore,
                    photo.getImageUrl()
            );
            log.info("市民街景回流新增街景点 photoId={} score={}", photo.getId(), vitalityScore);
        }
    }

    private float resolveVitalityScore(
            ImageAnalysisResultDto analysis,
            float green,
            float openness,
            float enclosure,
            float poiMix,
            float signDensity) {
        if (analysis.getComfortScore() != null) {
            return (float) VitalityScoreNormalizer.toHundredScale(analysis.getComfortScore());
        }
        // 与 VitalityServiceImpl 默认权重一致
        double g = clamp01(green) * 100;
        double o = clamp01(openness) * 100;
        double e = clamp01(enclosure) * 100;
        double p = clamp01(poiMix) * 100;
        double s = clamp01(signDensity) * 100;
        double score = 0.30 * g + 0.15 * o + 0.20 * p + 0.20 * s + 0.15 * e;
        return (float) Math.min(100.0, Math.max(0.0, score));
    }

    private static float nullToZero(Float value) {
        return value == null ? 0f : value;
    }

    private static double clamp01(float value) {
        return Math.min(1.0, Math.max(0.0, value));
    }
}
