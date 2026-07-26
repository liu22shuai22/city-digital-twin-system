package com.citydt.controller.publics;

import com.citydt.model.dto.GeoJsonFeatureCollection;
import com.citydt.model.dto.RoadVitalityProperties;
import com.citydt.model.dto.VitalityAroundDto;
import com.citydt.service.RoadVitalityService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public/vitality")
public class RoadVitalityController {

    @Autowired
    private RoadVitalityService roadVitalityService;

    @GetMapping("/map")
    public GeoJsonFeatureCollection<JsonNode, RoadVitalityProperties> getRoadVitality(
            @RequestParam Double minLng,
            @RequestParam Double minLat,
            @RequestParam Double maxLng,
            @RequestParam Double maxLat) {
        return roadVitalityService.getRoadVitalityByBounds(minLng, minLat, maxLng, maxLat);
    }

    @GetMapping("/around")
    public VitalityAroundDto getVitalityAround(
            @RequestParam Double lng,
            @RequestParam Double lat,
            @RequestParam(defaultValue = "500.0") Double radius) {
        return roadVitalityService.getRoadVitalityAround(lng, lat, radius);
    }
}