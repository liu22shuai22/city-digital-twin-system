package com.citydt.controller.admin;

import com.citydt.model.dto.SafetyScoreDto;
import com.citydt.service.SafetyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/safety")
public class SafetyController {

    @Autowired
    private SafetyService safetyService;

    @GetMapping("/evaluate")
    @PreAuthorize("hasRole('ADMIN')")
    public SafetyScoreDto evaluateSafety(
            @RequestParam Double lng,
            @RequestParam Double lat) {
        return safetyService.evaluateSafety(lng, lat);
    }
}
