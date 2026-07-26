package com.citydt.model.dto;

public class FairnessReportDto {
    private String facilityType;
    private Double giniCoefficient;
    private Double averageDistance;
    private Double p20Distance;
    private Double blindSpotRatio;

    public FairnessReportDto() {
    }

    public String getFacilityType() {
        return facilityType;
    }

    public void setFacilityType(String facilityType) {
        this.facilityType = facilityType;
    }

    public Double getGiniCoefficient() {
        return giniCoefficient;
    }

    public void setGiniCoefficient(Double giniCoefficient) {
        this.giniCoefficient = giniCoefficient;
    }

    public Double getAverageDistance() {
        return averageDistance;
    }

    public void setAverageDistance(Double averageDistance) {
        this.averageDistance = averageDistance;
    }

    public Double getP20Distance() {
        return p20Distance;
    }

    public void setP20Distance(Double p20Distance) {
        this.p20Distance = p20Distance;
    }

    public Double getBlindSpotRatio() {
        return blindSpotRatio;
    }

    public void setBlindSpotRatio(Double blindSpotRatio) {
        this.blindSpotRatio = blindSpotRatio;
    }
}
