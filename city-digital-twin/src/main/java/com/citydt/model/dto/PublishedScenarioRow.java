package com.citydt.model.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PublishedScenarioRow {
    private Long id;
    private Long scenarioId;
    private Integer isPublished;
    private LocalDateTime publishedAt;
    private String descriptionForPublic;
    private String name;
}
