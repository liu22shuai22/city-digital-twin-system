package com.citydt.model.dto;

import lombok.Data;

import java.util.List;

@Data
public class PublicFeedbackDetailDto {
    private Long id;
    private String type;
    private String status;
    private String statusLabel;
    private String content;
    private String time;
    private String imageUrl;
    private List<String> images;
    private String address;
    private String resultDesc;
}
