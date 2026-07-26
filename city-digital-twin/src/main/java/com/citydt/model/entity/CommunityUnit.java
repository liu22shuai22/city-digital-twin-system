package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("community_units")
public class CommunityUnit {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String geom;

    private Integer totalPop;

    private Float areaSqkm;
}
