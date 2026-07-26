package com.citydt.model.dto;

import lombok.Data;

@Data
public class SimulationPointPropertiesDto {
    private Long scenarioId;
    private Long pointId;
    private String actionType;
    private Float greenRatio;
    private Float openness;
    private Float enclosure;
    private Float poiMix;
    private Float signDensity;
    private Float vitalityScore;
}
