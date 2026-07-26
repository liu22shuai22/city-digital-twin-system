package com.citydt.controller.admin;

import com.citydt.model.dto.FairnessReportDto;
import com.citydt.service.FairnessService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/fairness")
public class FairnessController {

    @Autowired
    private FairnessService fairnessService;

    @GetMapping("/types")
    public List<String> getFacilityTypes() {
        return fairnessService.getAvailableFacilityTypes();
    }

    @PostMapping("/calculate/{facilityType}")
    public FairnessReportDto calculateFairness(@PathVariable String facilityType) {
        fairnessService.calculateAccessibilityForAllCommunities(facilityType);
        return fairnessService.calculateFairness(facilityType);
    }

    @PostMapping("/generateReports")
    public List<FairnessReportDto> generateAllReports() {
        return fairnessService.generateAllFairnessReports();
    }

    @GetMapping("/report/{facilityType}")
    public FairnessReportDto getFairnessReport(@PathVariable String facilityType) {
        return fairnessService.calculateFairness(facilityType);
    }
}
