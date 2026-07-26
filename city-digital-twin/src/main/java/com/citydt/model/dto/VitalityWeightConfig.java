package com.citydt.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VitalityWeightConfig {
    private Double greenRatio;
    private Double openness;
    private Double poiMix;
    private Double signDensity;
    private Double enclosure;

    public Double getTotalWeight() {
        return greenRatio + openness + poiMix + signDensity + enclosure;
    }

    public boolean isValid() {
        return greenRatio != null && openness != null && poiMix != null
                && signDensity != null && enclosure != null
                && getTotalWeight() > 0;
    }
}