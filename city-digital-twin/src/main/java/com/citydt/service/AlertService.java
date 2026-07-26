package com.citydt.service;

import com.citydt.model.dto.GeoJsonFeatureCollection;

public interface AlertService {
    GeoJsonFeatureCollection<Object, Object> getHotspotAlerts();
}
