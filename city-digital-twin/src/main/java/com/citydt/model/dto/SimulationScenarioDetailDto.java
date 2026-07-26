package com.citydt.model.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

@Data
public class SimulationScenarioDetailDto {
    private ScenarioDto scenario;
    private GeoJsonFeatureCollection<JsonNode, SimulationPointPropertiesDto> snapshotGeoJson;
}
