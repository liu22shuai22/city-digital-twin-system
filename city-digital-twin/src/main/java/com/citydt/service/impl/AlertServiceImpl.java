package com.citydt.service.impl;

import com.citydt.mapper.CitizenStreetPhotoMapper;
import com.citydt.mapper.CommunityUnitMapper;
import com.citydt.model.dto.*;
import com.citydt.model.entity.CommunityUnit;
import com.citydt.service.AlertService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AlertServiceImpl implements AlertService {

    private static final int MIN_PHOTO_COUNT = 3;
    private static final int COMFORT_THRESHOLD_WARNING = 40;
    private static final int COMFORT_THRESHOLD_CRITICAL = 30;

    @Autowired
    private CommunityUnitMapper communityUnitMapper;

    @Autowired
    private CitizenStreetPhotoMapper citizenStreetPhotoMapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public GeoJsonFeatureCollection<Object, Object> getHotspotAlerts() {
        List<CommunityUnit> communities = communityUnitMapper.selectList(null);
        List<GeoJsonFeature<Object, Object>> features = new ArrayList<>();

        Map<Long, PhotoStats> photoStatsMap = getPhotoStatsByCommunity();

        for (CommunityUnit community : communities) {
            PhotoStats stats = photoStatsMap.get(community.getId());
            if (stats == null || stats.getCount() < MIN_PHOTO_COUNT) {
                continue;
            }

            String severity = determineSeverity(stats.getAvgScore());
            if (severity == null) {
                continue;
            }

            try {
                Object geometry = objectMapper.readValue(community.getGeom(), Object.class);

                HotspotProperties properties = new HotspotProperties();
                properties.setCommunityId(community.getId());
                properties.setCommunityName(community.getName());
                properties.setSeverity(severity);
                properties.setPhotoCount(stats.getCount());
                properties.setAvgComfortScore(Math.round(stats.getAvgScore() * 100) / 100f);

                GeoJsonFeature<Object, Object> feature = new GeoJsonFeature<>();
                feature.setGeometry(geometry);
                feature.setProperties(properties);
                features.add(feature);
            } catch (JsonProcessingException e) {
                continue;
            }
        }

        return new GeoJsonFeatureCollection<>(features);
    }

    private Map<Long, PhotoStats> getPhotoStatsByCommunity() {
        List<HotspotAlertDto> statsList = citizenStreetPhotoMapper.getPhotoStatsByCommunity(MIN_PHOTO_COUNT);
        Map<Long, PhotoStats> result = new HashMap<>();

        for (HotspotAlertDto dto : statsList) {
            PhotoStats stats = new PhotoStats();
            stats.setCount(dto.getPhotoCount());
            stats.setAvgScore(dto.getAvgComfortScore());
            result.put(dto.getCommunityId(), stats);
        }

        return result;
    }

    private String determineSeverity(Float avgScore) {
        if (avgScore == null) {
            return null;
        }
        if (avgScore < COMFORT_THRESHOLD_CRITICAL) {
            return "critical";
        } else if (avgScore < COMFORT_THRESHOLD_WARNING) {
            return "warning";
        }
        return null;
    }

    private static class PhotoStats {
        private Integer count;
        private Float avgScore;

        public Integer getCount() {
            return count;
        }

        public void setCount(Integer count) {
            this.count = count;
        }

        public Float getAvgScore() {
            return avgScore;
        }

        public void setAvgScore(Float avgScore) {
            this.avgScore = avgScore;
        }
    }
}
