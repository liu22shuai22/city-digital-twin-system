package com.citydt.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import com.citydt.mapper.*;
import com.citydt.model.dto.FacilityDistanceDto;
import com.citydt.model.dto.FairnessReportDto;
import com.citydt.model.entity.*;
import com.citydt.service.FairnessService;
import com.citydt.service.GraphService;
import com.citydt.util.FacilityTypeSupport;
import com.citydt.util.GiniCalculator;
import com.citydt.util.GeometrySupport;
import org.locationtech.jts.geom.Coordinate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class FairnessServiceImpl implements FairnessService {

    private static final double ACCESSIBLE_FACILITY_THRESHOLD = 1000.0;

    @Autowired
    private CommunityUnitMapper communityUnitMapper;

    @Autowired
    private PoiMapper poiMapper;

    @Autowired
    private FacilityAccessibilityMapper facilityAccessibilityMapper;

    @Autowired
    private CityFairnessMapper cityFairnessMapper;

    @Autowired
    private GraphService graphService;

    @Override
    @Transactional
    public void calculateAccessibilityForAllCommunities(String facilityType) {
        String resolvedFacilityType = resolveFacilityType(facilityType);
        List<CommunityUnit> communities = communityUnitMapper.selectList(null);
        List<Poi> facilities = getFacilitiesByType(resolvedFacilityType);

        if (facilities.isEmpty()) {
            return;
        }

        Map<Long, Long> facilityNodeMap = new HashMap<>();
        for (Poi facility : facilities) {
            Coordinate coord = parseGeometry(facility.getGeom());
            if (coord != null) {
                Long facilityNodeId = graphService.findNearestNode(coord.x, coord.y);
                if (facilityNodeId != null) {
                    facilityNodeMap.put(facility.getId(), facilityNodeId);
                }
            }
        }

        if (facilityNodeMap.isEmpty()) {
            return;
        }

        List<FacilityAccessibility> toSave = new ArrayList<>();
        for (CommunityUnit community : communities) {
            Coordinate communityCoord = parseGeometry(community.getGeom());
            if (communityCoord == null) {
                continue;
            }

            Long communityNodeId = graphService.findNearestNode(communityCoord.x, communityCoord.y);
            if (communityNodeId == null) {
                continue;
            }

            FacilityDistanceDto nearest = findNearestFacility(communityNodeId, facilityNodeMap);

            FacilityAccessibility accessibility = new FacilityAccessibility();
            accessibility.setCommunityId(community.getId());
            accessibility.setFacilityType(resolvedFacilityType);
            accessibility.setMinDistance(nearest.getMinDistance());
            accessibility.setFacilityCount15min(nearest.getFacilityCount());
            accessibility.setScore(calculateAccessibilityScore(nearest.getMinDistance()));
            accessibility.setCalculatedAt(LocalDateTime.now());
            toSave.add(accessibility);
        }

        if (!toSave.isEmpty()) {
            QueryWrapper<FacilityAccessibility> wrapper = new QueryWrapper<>();
            wrapper.eq("facility_type", resolvedFacilityType);
            facilityAccessibilityMapper.delete(wrapper);
            Db.saveBatch(toSave);
        }
    }

    @Override
    public FairnessReportDto calculateFairness(String facilityType) {
        String resolvedFacilityType = resolveFacilityType(facilityType);
        QueryWrapper<FacilityAccessibility> wrapper = new QueryWrapper<>();
        wrapper.eq("facility_type", resolvedFacilityType);
        List<FacilityAccessibility> accessibilityList = facilityAccessibilityMapper.selectList(wrapper);

        if (accessibilityList.isEmpty()) {
            return null;
        }

        List<Double> distances = accessibilityList.stream()
                .map(FacilityAccessibility::getMinDistance)
                .filter(d -> d != null && d >= 0)
                .map(Float::doubleValue)
                .sorted()
                .collect(Collectors.toList());

        double gini = GiniCalculator.calculateGiniCoefficient(distances);
        double avgDistance = distances.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double p20Distance = GiniCalculator.calculateP20Distance(distances);
        double blindSpotRatio = GiniCalculator.calculateBlindSpotRatio(distances, 1000.0);

        FairnessReportDto report = new FairnessReportDto();
        report.setFacilityType(resolvedFacilityType);
        report.setGiniCoefficient(gini);
        report.setAverageDistance(avgDistance);
        report.setP20Distance(p20Distance);
        report.setBlindSpotRatio(blindSpotRatio);

        CityFairness fairness = new CityFairness();
        fairness.setFacilityType(resolvedFacilityType);
        fairness.setGiniCoefficient((float) gini);
        fairness.setAverageDistance((float) avgDistance);
        fairness.setP20Distance((float) p20Distance);
        fairness.setBlindSpotArea((float) (blindSpotRatio * 100));
        fairness.setEvaluatedAt(LocalDateTime.now());

        QueryWrapper<CityFairness> deleteWrapper = new QueryWrapper<>();
        deleteWrapper.eq("facility_type", resolvedFacilityType);
        cityFairnessMapper.delete(deleteWrapper);

        cityFairnessMapper.insert(fairness);

        return report;
    }

    @Override
    public List<String> getAvailableFacilityTypes() {
        return poiMapper.selectDistinctCategories();
    }

    @Override
    public List<FairnessReportDto> generateAllFairnessReports() {
        List<String> facilityTypes = getAvailableFacilityTypes();
        List<FairnessReportDto> reports = new ArrayList<>();

        for (String facilityType : facilityTypes) {
            calculateAccessibilityForAllCommunities(facilityType);
            FairnessReportDto report = calculateFairness(facilityType);
            if (report != null) {
                reports.add(report);
            }
        }

        return reports;
    }

    private List<Poi> getFacilitiesByType(String facilityType) {
        if (facilityType == null || facilityType.isEmpty()) {
            return poiMapper.selectList(null);
        }
        QueryWrapper<Poi> wrapper = new QueryWrapper<>();
        wrapper.eq("category", facilityType);
        wrapper.select("id", "name", "category", "ST_AsText(geom) as geom");
        return poiMapper.selectList(wrapper);
    }

    private String resolveFacilityType(String facilityType) {
        if (facilityType == null || facilityType.isBlank()) {
            return null;
        }

        String resolvedFacilityType = FacilityTypeSupport.resolveFacilityType(
                facilityType, getAvailableFacilityTypes());
        if (resolvedFacilityType == null) {
            return null;
        }
        return resolvedFacilityType;
    }

    private FacilityDistanceDto findNearestFacility(
            Long communityNodeId,
            Map<Long, Long> facilityNodeMap) {

        FacilityDistanceDto result = new FacilityDistanceDto();
        result.setMinDistance(Float.POSITIVE_INFINITY);
        result.setFacilityCount(0);

        Map<Long, Double> distances = graphService.getShortestDistancesFromNode(communityNodeId);
        for (Long facilityNodeId : facilityNodeMap.values()) {
            Double distance = distances.get(facilityNodeId);
            if (distance == null || !Double.isFinite(distance)) {
                continue;
            }

            if (distance < result.getMinDistance()) {
                result.setMinDistance(distance.floatValue());
            }
            if (distance <= ACCESSIBLE_FACILITY_THRESHOLD) {
                result.setFacilityCount(result.getFacilityCount() + 1);
            }
        }

        if (!Float.isFinite(result.getMinDistance())) {
            result.setMinDistance(0f);
        }

        return result;
    }

    private Coordinate parseGeometry(String geomWkt) {
        return GeometrySupport.extractRepresentativeCoordinate(geomWkt);
    }

    private float calculateAccessibilityScore(float distance) {
        if (distance <= 300) {
            return 100;
        } else if (distance <= 600) {
            return 80;
        } else if (distance <= 1000) {
            return 60;
        } else if (distance <= 1500) {
            return 40;
        } else if (distance <= 2000) {
            return 20;
        } else {
            return 0;
        }
    }
}
