package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("road_nodes")
public class RoadNode {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String osmId;

    private String geom;

    private Integer isIntersection;
}
