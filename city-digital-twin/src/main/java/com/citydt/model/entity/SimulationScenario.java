package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("simulation_scenarios")
public class SimulationScenario {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String description;

    private Integer isBaseline;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
