package com.citydt.model.dto;

import lombok.Data;
import java.util.List;

@Data
public class VitalityAroundDto {
    private Boolean hasVitalityData;
    private Double vitalityScore;
    private String greenViewLabel;
    private String greenViewDescription;
    private String popularityDescription;
    private String overallSuggestion;
    private Integer streetSampleCount;
    private Integer facilityCount;
    private Double nearestSampleDistanceM;
    private Double nearestSampleLng;
    private Double nearestSampleLat;
    
    private List<NearbyFacilityDto> nearbyFacilities;
    private List<ComfortStreetDto> comfortStreets;

    @Data
    public static class NearbyFacilityDto {
        private String name;
        private String category;
        private String distance;
    }

    @Data
    public static class ComfortStreetDto {
        private Long id;
        private String name;
        private Double vitalityScore;
        private Double greenViewRate;
        private Double lng;
        private Double lat;
        private Double distanceM;
    }
}
