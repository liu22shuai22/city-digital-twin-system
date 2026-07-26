package com.citydt.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.util.Map;

@Data
public class SimulationModifyRequestDto {
    @NotNull(message = "scenarioId 不能为空")
    @Positive(message = "scenarioId 必须为正数")
    private Long scenarioId;

    @NotBlank(message = "actionType 不能为空")
    private String actionType;

    @NotNull(message = "lng 不能为空")
    private Double lng;

    @NotNull(message = "lat 不能为空")
    private Double lat;

    @PositiveOrZero(message = "radius 不能为负数")
    private Double radius;

    private Map<String, Object> params;

    public ModificationDto toModificationDto() {
        ModificationDto dto = new ModificationDto();
        dto.setActionType(actionType);
        dto.setLng(lng);
        dto.setLat(lat);
        dto.setRadius(radius);
        dto.setParams(params);
        return dto;
    }
}
