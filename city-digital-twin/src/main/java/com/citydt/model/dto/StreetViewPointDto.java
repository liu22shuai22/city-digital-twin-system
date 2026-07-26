package com.citydt.model.dto;

import lombok.Data;

@Data
public class StreetViewPointDto {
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
}
