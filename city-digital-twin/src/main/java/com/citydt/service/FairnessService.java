package com.citydt.service;

import com.citydt.model.dto.FairnessReportDto;

import java.util.List;

public interface FairnessService {

    void calculateAccessibilityForAllCommunities(String facilityType);

    FairnessReportDto calculateFairness(String facilityType);

    List<String> getAvailableFacilityTypes();

    List<FairnessReportDto> generateAllFairnessReports();
}
