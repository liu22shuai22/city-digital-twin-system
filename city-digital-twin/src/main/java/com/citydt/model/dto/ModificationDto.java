package com.citydt.model.dto;

import lombok.Data;

import java.util.Map;

@Data
public class ModificationDto {
    private String actionType;
    private Double lng;
    private Double lat;
    private Double radius;
    private Map<String, Object> params;
}
