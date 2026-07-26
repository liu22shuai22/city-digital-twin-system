package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("scenario_modifications")
public class ScenarioModification {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long scenarioId;

    private String actionType;

    private String geom;

    private String params;

    private String description;

    private LocalDateTime createdAt;
}
