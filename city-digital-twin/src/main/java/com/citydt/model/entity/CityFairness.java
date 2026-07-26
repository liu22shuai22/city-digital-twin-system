package com.citydt.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("city_fairness")
public class CityFairness {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private String facilityType;

    private Float giniCoefficient;

    private Float averageDistance;

    private Float p20Distance;

    private Float blindSpotArea;

    private LocalDateTime evaluatedAt;
}
