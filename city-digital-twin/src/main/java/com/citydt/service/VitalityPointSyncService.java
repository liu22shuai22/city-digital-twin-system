package com.citydt.service;

import com.citydt.model.dto.ImageAnalysisResultDto;
import com.citydt.model.entity.CitizenStreetPhoto;

/**
 * 将市民街景分析结果回流到 street_view_points，参与附近活力聚合。
 */
public interface VitalityPointSyncService {

    /**
     * 按坐标在 25m 内 upsert；成功分析后调用。
     */
    void upsertFromCitizenPhoto(CitizenStreetPhoto photo, ImageAnalysisResultDto analysis);
}
