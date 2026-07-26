package com.citydt.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StreetPhotoUploadResultDto {
    private Long photoId;
    private String imageUrl;
    private Float greenRatio;
    private Float openness;
    private Float enclosure;
    private Integer comfortScore;
    private String evaluation;
    private String status;
}