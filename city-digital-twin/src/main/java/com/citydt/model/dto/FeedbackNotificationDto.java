package com.citydt.model.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FeedbackNotificationDto {
    private Long feedbackId;
    private String content;
    private String status;
    private String statusText;
    private LocalDateTime updatedAt;
    private String message;

    public FeedbackNotificationDto() {}

    public FeedbackNotificationDto(Long feedbackId, String content, String status, String message) {
        this.feedbackId = feedbackId;
        this.content = content;
        this.status = status;
        this.statusText = convertStatusToText(status);
        this.updatedAt = LocalDateTime.now();
        this.message = message;
    }

    private String convertStatusToText(String status) {
        if ("reviewed".equals(status)) {
            return "已处理";
        } else if ("closed".equals(status)) {
            return "已关闭";
        } else if ("open".equals(status)) {
            return "待处理";
        }
        return status;
    }
}