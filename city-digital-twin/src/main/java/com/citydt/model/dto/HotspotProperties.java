package com.citydt.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class HotspotProperties {
    private Long communityId;
    private String communityName;
    private String severity;
    private Integer photoCount;
    private Float avgComfortScore;
}
