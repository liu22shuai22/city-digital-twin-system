package com.citydt.controller.admin;

import com.citydt.model.dto.GeoJsonFeatureCollection;
import com.citydt.service.AlertService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/alerts")
public class AlertController {

    @Autowired
    private AlertService alertService;

    @GetMapping("/hotspots")
    @PreAuthorize("hasRole('ADMIN')")
    public GeoJsonFeatureCollection<Object, Object> getHotspotAlerts() {
        return alertService.getHotspotAlerts();
    }
}
