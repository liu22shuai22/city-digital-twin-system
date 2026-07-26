package com.citydt.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserStatsDto {
    private Integer points;
    private Integer ranking;
    private Integer voteCount;
    private Integer feedbackCount;
}
