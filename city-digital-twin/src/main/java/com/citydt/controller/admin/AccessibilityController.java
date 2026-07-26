package com.citydt.controller.admin;

import com.citydt.model.dto.GeoJsonFeature;
import com.citydt.model.dto.ServiceAreaPropertiesDto;
import com.citydt.service.AccessibilityService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/reachability")
public class AccessibilityController {

    @Autowired
    private AccessibilityService accessibilityService;

    @GetMapping("/serviceArea")
    public GeoJsonFeature<JsonNode, ServiceAreaPropertiesDto> getServiceArea(
            @RequestParam Double lng,
            @RequestParam Double lat,
            @RequestParam(required = false) String facilityType,
            @RequestParam Double maxDist) {
        return accessibilityService.calculateServiceArea(lng, lat, facilityType, maxDist);
    }
}
