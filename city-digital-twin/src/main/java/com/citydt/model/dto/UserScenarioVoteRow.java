package com.citydt.model.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserScenarioVoteRow {
    private Long scenarioId;
    private String scenarioName;
    private LocalDateTime votedAt;
    private Integer agreeCount;
    private Integer disagreeCount;
}
