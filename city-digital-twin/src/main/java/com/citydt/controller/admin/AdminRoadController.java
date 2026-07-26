package com.citydt.controller.admin;

import com.citydt.model.dto.GeoJsonFeatureCollection;
import com.citydt.model.dto.RoadGeoJsonProperties;
import com.citydt.service.RoadService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/roads")
public class AdminRoadController {

    @Autowired
    private RoadService roadService;

    @GetMapping
    public GeoJsonFeatureCollection<JsonNode, RoadGeoJsonProperties> getRoads(
            @RequestParam Double minLng,
            @RequestParam Double minLat,
            @RequestParam Double maxLng,
            @RequestParam Double maxLat) {
        return roadService.getRoadsByBounds(minLng, minLat, maxLng, maxLat);
    }

    @GetMapping(value = "/tiles/{z}/{x}/{y}.mvt", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public byte[] getRoadsMvt(
            @PathVariable int z,
            @PathVariable int x,
            @PathVariable int y) {
        return roadService.getRoadsMvt(z, x, y);
    }
}
