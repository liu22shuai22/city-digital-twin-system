package com.citydt.model.dto;

import lombok.Data;

@Data
public class PublicScenarioDetailDto {
    private Long id;
    private String name;
    private String description;
    private String publishedAt;
    private Integer agreeCount;
    private Integer disagreeCount;
    private Integer totalVoteCount;
    private Boolean hasVoted;
    private String beforeText;
    private String afterText;
}
