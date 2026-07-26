package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("population_grid")
public class PopulationGrid {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String geom;

    private Integer popCount;

    private Float density;
}
