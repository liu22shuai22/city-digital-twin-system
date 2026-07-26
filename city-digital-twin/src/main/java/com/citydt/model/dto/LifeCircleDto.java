package com.citydt.model.dto;

import lombok.Data;

import java.util.List;

@Data
public class LifeCircleDto {
    private Double centerLng;
    private Double centerLat;
    /** 15 分钟步行圈半径（米），约 1.3m/s × 15min */
    private Integer walkRadiusMeters;
    private List<NearbyFacilityDto> facilities;
}
