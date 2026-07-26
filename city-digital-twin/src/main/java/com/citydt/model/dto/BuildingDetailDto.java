package com.citydt.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BuildingDetailDto {
    private Long id;
    private String osmId;
    private String name;
    private String buildingType;
    private Float height;
    private Integer floorCount;
    private Float area;
    private String geometry;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
