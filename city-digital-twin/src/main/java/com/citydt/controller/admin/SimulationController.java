package com.citydt.controller.admin;

import com.citydt.model.dto.CreateScenarioDto;
import com.citydt.model.dto.GeoJsonFeatureCollection;
import com.citydt.model.dto.ScenarioDto;
import com.citydt.model.dto.SimulationModifyRequestDto;
import com.citydt.model.dto.SimulationPointPropertiesDto;
import com.citydt.model.dto.SimulationScenarioDetailDto;
import com.citydt.model.dto.SimulationResultDto;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import com.citydt.service.SimulationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/simulation")
public class SimulationController {

    @Autowired
    private SimulationService simulationService;

    @PostMapping("/modify")
    public SimulationResultDto modifyScenario(@Valid @RequestBody SimulationModifyRequestDto requestDto) {
        return simulationService.modifyScenario(requestDto.getScenarioId(), requestDto.toModificationDto());
    }

    @GetMapping("/scenarios")
    public List<ScenarioDto> getAllScenarios() {
        return simulationService.getAllScenarios();
    }

    @PostMapping("/scenarios")
    public ScenarioDto createScenario(@Valid @RequestBody CreateScenarioDto dto) {
        return simulationService.createScenario(dto);
    }

    @GetMapping("/scenarios/{id}")
    public ScenarioDto getScenarioById(@PathVariable Long id) {
        return simulationService.getScenarioById(id);
    }

    @GetMapping("/scenarios/{id}/snapshot")
    public GeoJsonFeatureCollection<JsonNode, SimulationPointPropertiesDto> getScenarioSnapshot(
            @PathVariable Long id) {
        return simulationService.getScenarioSnapshotGeoJson(id);
    }

    @GetMapping("/scenarios/{id}/detail")
    public SimulationScenarioDetailDto getScenarioDetail(@PathVariable Long id) {
        return simulationService.getScenarioDetail(id);
    }
}
