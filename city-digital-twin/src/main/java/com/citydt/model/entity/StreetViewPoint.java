package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("street_view_points")
public class StreetViewPoint {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long roadId;

    private Integer seq;

    private String geom;

    private Float greenRatio;

    private Float openness;

    private Float enclosure;

    private Float poiMix;

    private Float signDensity;

    private Float vitalityScore;

    private String imageUrl;

    private Float heading;

    private LocalDateTime processedAt;

    private LocalDateTime createdAt;
}
