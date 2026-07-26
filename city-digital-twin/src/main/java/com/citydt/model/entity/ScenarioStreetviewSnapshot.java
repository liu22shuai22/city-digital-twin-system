package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("scenario_streetview_snapshot")
public class ScenarioStreetviewSnapshot {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long scenarioId;

    private Long pointId;

    private String geom;

    private Float greenRatio;

    private Float openness;

    private Float enclosure;

    private Float poiMix;

    private Float vitalityScore;
}
