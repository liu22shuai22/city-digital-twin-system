package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("scenario_votes")
public class ScenarioVote {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long scenarioId;

    private String userToken;

    private Long userId;

    private String voteType;

    private String comment;

    private LocalDateTime createdAt;
}
