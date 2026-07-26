package com.citydt.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImageAnalysisResultDto {
    private Float greenRatio;
    private Float openness;
    private Float enclosure;
    private Integer comfortScore;
    private String evaluation;
    private boolean success;
    private String errorMessage;

    public static ImageAnalysisResultDto failed(String message) {
        ImageAnalysisResultDto result = new ImageAnalysisResultDto();
        result.setGreenRatio(null);
        result.setOpenness(null);
        result.setEnclosure(null);
        result.setComfortScore(null);
        result.setEvaluation(message);
        result.setSuccess(false);
        result.setErrorMessage(message);
        return result;
    }
}