package com.citydt.service;

import com.citydt.model.dto.CreateScenarioDto;
import com.citydt.model.dto.GeoJsonFeatureCollection;
import com.citydt.model.dto.ModificationDto;
import com.citydt.model.dto.ScenarioDto;
import com.citydt.model.dto.SimulationPointPropertiesDto;
import com.citydt.model.dto.SimulationScenarioDetailDto;
import com.citydt.model.dto.SimulationResultDto;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public interface SimulationService {

    SimulationResultDto modifyScenario(Long scenarioId, ModificationDto dto);

    List<ScenarioDto> getAllScenarios();

    ScenarioDto createScenario(CreateScenarioDto dto);

    ScenarioDto getScenarioById(Long id);

    GeoJsonFeatureCollection<JsonNode, SimulationPointPropertiesDto> getScenarioSnapshotGeoJson(Long scenarioId);

    SimulationScenarioDetailDto getScenarioDetail(Long scenarioId);
}
