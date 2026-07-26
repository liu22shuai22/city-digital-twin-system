package com.citydt.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GeoJsonFeature<G, P> {
    private String type = "Feature";
    private G geometry;
    private P properties;
}
