package com.citydt.controller.admin;

import com.citydt.model.dto.BuildingDetailDto;
import com.citydt.model.dto.GeoJsonFeatureCollection;
import com.citydt.model.dto.GeoJsonProperties;
import com.citydt.service.BuildingService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/buildings")
public class AdminBuildingController {

    @Autowired
    private BuildingService buildingService;

    @GetMapping
    public GeoJsonFeatureCollection<JsonNode, GeoJsonProperties> getBuildings(
            @RequestParam Double minLng,
            @RequestParam Double minLat,
            @RequestParam Double maxLng,
            @RequestParam Double maxLat) {
        return buildingService.getBuildingsByBounds(minLng, minLat, maxLng, maxLat);
    }

    @GetMapping("/{id}")
    public BuildingDetailDto getBuildingDetail(@PathVariable Long id) {
        return buildingService.getBuildingDetailById(id);
    }
}
