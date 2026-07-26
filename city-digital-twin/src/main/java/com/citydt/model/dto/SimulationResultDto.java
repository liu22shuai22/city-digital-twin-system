package com.citydt.model.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

import java.util.List;

@Data
public class SimulationResultDto {
    private Long scenarioId;
    private String scenarioName;
    private String actionType;
    private Integer affectedPointsCount;
    private List<ModificationResultDto> affectedPoints;
    private GeoJsonFeatureCollection<JsonNode, SimulationPointPropertiesDto> affectedPointsGeoJson;
    private String message;
}
