package com.citydt.controller.admin;

import com.citydt.model.dto.VitalityMapDto;
import com.citydt.service.VitalityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/vitality")
public class VitalityController {

    @Autowired
    private VitalityService vitalityService;

    @GetMapping("/map")
    public List<VitalityMapDto> getVitalityMap(
            @RequestParam Double minLng,
            @RequestParam Double minLat,
            @RequestParam Double maxLng,
            @RequestParam Double maxLat) {
        return vitalityService.getVitalityMapData(minLng, minLat, maxLng, maxLat);
    }
}
