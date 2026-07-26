package com.citydt.model.dto;

import lombok.Data;

@Data
public class NearestSamplePointDto {
    private Double lng;
    private Double lat;
    private Double distanceM;
}
