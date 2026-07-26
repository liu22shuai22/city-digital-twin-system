package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("roads")
public class Road {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String osmId;

    private String name;

    private String roadType;

    private Integer oneway;

    private Integer lanes;

    private Integer maxspeed;

    private Float width;

    private String geom;

    private Float length;

    private LocalDateTime createdAt;
}
