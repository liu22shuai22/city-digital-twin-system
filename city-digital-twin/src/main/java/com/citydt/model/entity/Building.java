package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("buildings")
public class Building {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String osmId;

    private String name;

    private String buildingType;

    private Float height;

    private Integer floorCount;

    private String geom;

    private Float area;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
