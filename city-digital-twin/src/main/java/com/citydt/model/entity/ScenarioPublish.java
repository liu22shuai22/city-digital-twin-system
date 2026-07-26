package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("scenario_publish")
public class ScenarioPublish {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long scenarioId;

    private Integer isPublished;

    private LocalDateTime publishedAt;

    private String descriptionForPublic;
}
