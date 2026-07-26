package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("facility_accessibility")
public class FacilityAccessibility {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long communityId;

    private String facilityType;

    private Float minDistance;

    private Integer facilityCount15min;

    private Float score;

    private LocalDateTime calculatedAt;
}
