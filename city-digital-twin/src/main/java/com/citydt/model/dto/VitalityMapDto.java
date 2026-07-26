package com.citydt.model.dto;

import lombok.Data;

@Data
public class VitalityMapDto {
    private Long roadId;
    private Float vitalityScore;
    private Float greenRatio;
    private String color;

    public static String getColorByScore(Float score) {
        if (score == null) {
            return "#6B7A8F";
        }
        if (score <= 30) {
            return "#6B7A8F";
        }
        if (score <= 60) {
            return "#FFC107";
        }
        return "#4CAF50";
    }
}
