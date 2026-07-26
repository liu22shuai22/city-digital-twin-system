package com.citydt.service;

import com.citydt.model.dto.SafetyScoreDto;

public interface SafetyService {
    /**
     * 根据经纬度评估该区域的街道安全性
     * @param lng 经度
     * @param lat 纬度
     * @return 安全性评分及明细
     */
    SafetyScoreDto evaluateSafety(Double lng, Double lat);
}
