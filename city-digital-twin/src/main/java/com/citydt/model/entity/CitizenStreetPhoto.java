package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("citizen_street_photos")
public class CitizenStreetPhoto {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String userToken;

    private Double lng;

    private Double lat;

    private String geom;

    private String imageUrl;

    private Float greenRatio;

    private Float openness;

    private Float enclosure;

    private Integer comfortScore;

    private String evaluation;

    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime processedAt;
}