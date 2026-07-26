package com.citydt.model.dto;

import lombok.Data;

@Data
public class MyFeedbackItemDto {
    private Long id;
    private String type;
    private String status;
    private String statusLabel;
    private String content;
    private String time;
    private String imageUrl;
    private String address;
    private String adminReply;
}
