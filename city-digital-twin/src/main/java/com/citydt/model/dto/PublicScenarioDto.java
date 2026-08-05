package com.citydt.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PublicScenarioDto {
    private Long id;
    private String name;
    private String description;
    private Integer totalVoteCount;
    private Integer agreeCount;
    private Integer disagreeCount;
    private String publishedAt;
    private Boolean isUpcoming;
    private Boolean isHistory;
    private Integer waitDays;
    private Boolean hasVoted;
    /** 历史投票中：方案仍在公示投票期内 */
    private Boolean ongoing;
    private String date;
}
