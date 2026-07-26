package com.citydt.model.dto;

public class FacilityDistanceDto {
    private Float minDistance;
    private Integer facilityCount;

    public FacilityDistanceDto() {
    }

    public Float getMinDistance() {
        return minDistance;
    }

    public void setMinDistance(Float minDistance) {
        this.minDistance = minDistance;
    }

    public Integer getFacilityCount() {
        return facilityCount;
    }

    public void setFacilityCount(Integer facilityCount) {
        this.facilityCount = facilityCount;
    }
}
