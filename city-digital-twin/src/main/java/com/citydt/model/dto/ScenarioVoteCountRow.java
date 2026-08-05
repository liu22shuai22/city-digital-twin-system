package com.citydt.model.dto;

import lombok.Data;

@Data
public class ScenarioVoteCountRow {
    private Long scenarioId;
    private Integer agreeCount;
    private Integer disagreeCount;
}
