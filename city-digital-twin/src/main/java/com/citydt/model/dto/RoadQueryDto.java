package com.citydt.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoadQueryDto {
    private Long id;
    private String osmId;
    private String name;
    private String roadType;
    private Integer oneway;
    private Integer lanes;
    private Integer maxspeed;
    private Float width;
    private Float length;
    private String geometry;
}
