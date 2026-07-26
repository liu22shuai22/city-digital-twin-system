package com.citydt.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ModificationResultDto {
    private Long pointId;
    private String geometry;
    private String actionType;
    private Float oldGreenRatio;
    private Float newGreenRatio;
    private Float oldOpenness;
    private Float newOpenness;
    private Float oldEnclosure;
    private Float newEnclosure;
    private Float oldPoiMix;
    private Float newPoiMix;
    private Float oldSignDensity;
    private Float newSignDensity;
    private Float oldVitalityScore;
    private Float newVitalityScore;
}
