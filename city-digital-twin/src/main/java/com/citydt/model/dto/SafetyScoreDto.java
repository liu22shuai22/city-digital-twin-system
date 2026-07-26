package com.citydt.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SafetyScoreDto {
    private Double score; // 0.0 - 1.0
    private Double surveillanceScore;
    private Double incidentScore;
    private Double environmentScore;
    private String details;
}
