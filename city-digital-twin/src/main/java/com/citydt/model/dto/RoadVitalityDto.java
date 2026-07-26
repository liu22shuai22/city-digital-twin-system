package com.citydt.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoadVitalityDto {
    private Long road_id;
    private String road_name;
    private String geometry;
    private Float vitality_score;
    private Float green_ratio;

    public String getColor() {
        if (vitality_score == null) {
            return "#95a5a6";
        }
        if (vitality_score <= 30) {
            return "#95a5a6";
        } else if (vitality_score <= 60) {
            return "#f39c12";
        } else {
            return "#27ae60";
        }
    }
}