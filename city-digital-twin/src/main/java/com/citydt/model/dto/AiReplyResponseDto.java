package com.citydt.model.dto;

import lombok.Data;

@Data
public class AiReplyResponseDto {

    private String content;

    private String model;

    private Long feedbackId;
}