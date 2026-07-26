package com.citydt.model.dto;

public class ServiceAreaPropertiesDto {
    private String facilityType;
    private Long facilityId;
    private String facilityName;
    private Double centerLng;
    private Double centerLat;
    private Double maxDistance;

    public ServiceAreaPropertiesDto() {
    }

    public ServiceAreaPropertiesDto(String facilityType, Double centerLng, Double centerLat, Double maxDistance) {
        this.facilityType = facilityType;
        this.centerLng = centerLng;
        this.centerLat = centerLat;
        this.maxDistance = maxDistance;
    }

    public String getFacilityType() {
        return facilityType;
    }

    public void setFacilityType(String facilityType) {
        this.facilityType = facilityType;
    }

    public Long getFacilityId() {
        return facilityId;
    }

    public void setFacilityId(Long facilityId) {
        this.facilityId = facilityId;
    }

    public String getFacilityName() {
        return facilityName;
    }

    public void setFacilityName(String facilityName) {
        this.facilityName = facilityName;
    }

    public Double getCenterLng() {
        return centerLng;
    }

    public void setCenterLng(Double centerLng) {
        this.centerLng = centerLng;
    }

    public Double getCenterLat() {
        return centerLat;
    }

    public void setCenterLat(Double centerLat) {
        this.centerLat = centerLat;
    }

    public Double getMaxDistance() {
        return maxDistance;
    }

    public void setMaxDistance(Double maxDistance) {
        this.maxDistance = maxDistance;
    }
}
