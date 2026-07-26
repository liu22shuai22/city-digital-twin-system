package com.citydt.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class StreetAnalysisRemoteResult {
    private boolean success;

    @JsonProperty("isStreetView")
    private boolean streetView;

    private Float greenRatio;
    private Float openness;
    private Float enclosure;
    private Integer comfortScore;
    private String evaluation;
    private String errorMessage;
    private String engine;
}
