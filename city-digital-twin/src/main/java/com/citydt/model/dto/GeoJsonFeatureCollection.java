package com.citydt.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GeoJsonFeatureCollection<G, P> {
    private String type = "FeatureCollection";
    private List<GeoJsonFeature<G, P>> features;

    public GeoJsonFeatureCollection(List<GeoJsonFeature<G, P>> features) {
        this.features = features;
    }
}
