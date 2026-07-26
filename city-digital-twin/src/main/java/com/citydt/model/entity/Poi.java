package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("pois")
public class Poi {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String category;

    private String subCategory;

    private String address;

    private String geom;

    private LocalDateTime createdAt;
}
