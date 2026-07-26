package com.citydt.model.dto;

import lombok.Data;

@Data
public class NearbyFacilityDto {
    private Long id;
    private String name;
    private String category;
    private String categoryLabel;
    private String address;
    private Double distance;
    private Double lat;
    private Double lng;
}
