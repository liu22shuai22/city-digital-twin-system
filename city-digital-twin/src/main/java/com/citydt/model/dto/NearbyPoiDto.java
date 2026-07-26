package com.citydt.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NearbyPoiDto {
    private Long id;
    private String name;
    private String category;
    private String subCategory;
    private String address;
    private Double distance;
}
