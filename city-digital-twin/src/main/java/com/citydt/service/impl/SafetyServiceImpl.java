package com.citydt.service.impl;

import com.citydt.mapper.PoiMapper;
import com.citydt.mapper.StreetViewPointMapper;
import com.citydt.model.dto.SafetyScoreDto;
import com.citydt.model.entity.Poi;
import com.citydt.model.entity.StreetViewPoint;
import com.citydt.service.SafetyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SafetyServiceImpl implements SafetyService {

    @Autowired
    private PoiMapper poiMapper;

    @Autowired
    private StreetViewPointMapper streetViewPointMapper;

    @Override
    public SafetyScoreDto evaluateSafety(Double lng, Double lat) {
        // 1. 监控覆盖度 (Surveillance Score)
        // 查找 1km 内的派出所或警察点位
        int policeCount = poiMapper.countByCategoryInRange(lng, lat, "police", 1000.0);
        double surveillanceScore = Math.min(policeCount * 0.2 + 0.4, 1.0); // 基础0.4，每个警察点加0.2

        // 2. 治安事件评分：无独立事件表时，用 500m 内 POI 密度近似人流繁忙度
        int nearbyPoiCount = poiMapper.countInRange(lng, lat, 500.0);
        double incidentScore = Math.max(0.72, 0.96 - nearbyPoiCount * 0.004);

        // 3. 环境安全性 (Environment Score) - 基于街景指标：开敞度越高、围合度适中越安全
        List<StreetViewPoint> points = streetViewPointMapper.selectPointsWithinRadius(lng, lat, 500.0);
        double environmentScore = 0.6; // 默认值
        if (!points.isEmpty()) {
            double avgOpenness = points.stream().mapToDouble(StreetViewPoint::getOpenness).average().orElse(0.5);
            double avgEnclosure = points.stream().mapToDouble(StreetViewPoint::getEnclosure).average().orElse(0.5);
            // 算法：开敞度占60%，(1-围合度)占40%
            environmentScore = avgOpenness * 0.6 + (1 - avgEnclosure) * 0.4;
        }

        // 权重计算总分
        double totalScore = surveillanceScore * 0.4 + incidentScore * 0.3 + environmentScore * 0.3;

        SafetyScoreDto dto = new SafetyScoreDto();
        dto.setScore(Math.round(totalScore * 100.0) / 100.0);
        dto.setSurveillanceScore(Math.round(surveillanceScore * 100.0) / 100.0);
        dto.setIncidentScore(Math.round(incidentScore * 100.0) / 100.0);
        dto.setEnvironmentScore(Math.round(environmentScore * 100.0) / 100.0);
        dto.setDetails("基于周边" + policeCount + "个安防点、" + nearbyPoiCount + "个兴趣点及街景开敞度评估");

        return dto;
    }
}
