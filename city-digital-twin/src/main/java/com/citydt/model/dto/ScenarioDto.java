package com.citydt.model.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ScenarioDto {
    private Long id;
    private String name;
    private String description;
    private Integer isBaseline;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
