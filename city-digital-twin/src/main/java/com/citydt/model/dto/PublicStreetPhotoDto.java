package com.citydt.model.dto;

import lombok.Data;

@Data
public class PublicStreetPhotoDto {
    private Long id;
    private Double lng;
    private Double lat;
    private String imageUrl;
    private Float greenRatio;
    private Float openness;
    private Float enclosure;
    private Integer comfortScore;
    private String evaluation;
    private String status;
    private String createdAt;
}
