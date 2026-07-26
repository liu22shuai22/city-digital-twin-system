package com.citydt.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VoteDto {

    @NotNull(message = "scenarioId 不能为空")
    @Positive(message = "scenarioId 必须为正数")
    private Long scenarioId;

    @NotBlank(message = "voteType 不能为空")
    private String voteType;

    private String comment;
}
