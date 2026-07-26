package com.citydt.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoadVitalityProperties {
    private Long road_id;
    private String road_name;
    private Integer vitality_score;
    private Float green_ratio;
    private String color;
}