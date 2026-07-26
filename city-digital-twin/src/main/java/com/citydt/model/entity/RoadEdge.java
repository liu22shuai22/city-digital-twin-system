package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("road_edges")
public class RoadEdge {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long roadId;

    private Long nodeFrom;

    private Long nodeTo;

    private Float cost;
}
