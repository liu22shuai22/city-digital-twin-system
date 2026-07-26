package com.citydt.websocket;

import com.citydt.model.dto.FeedbackNotificationDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
public class FeedbackWebSocketService {

    private static final Logger logger = LoggerFactory.getLogger(FeedbackWebSocketService.class);

    private final SimpMessagingTemplate messagingTemplate;

    public FeedbackWebSocketService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void notifyFeedbackStatusChanged(Long userId, Long feedbackId, String content, String newStatus, String operatorName) {
        String destination = "/topic/feedback/user/" + userId;

        String message = String.format("您的反馈「%s」已被「%s」处理，状态变更为：%s",
                truncateContent(content, 20),
                operatorName,
                convertStatusToText(newStatus));

        FeedbackNotificationDto notification = new FeedbackNotificationDto(feedbackId, content, newStatus, message);

        messagingTemplate.convertAndSend(destination, notification);
        logger.info("Sent feedback notification to user {}: feedbackId={}, status={}", userId, feedbackId, newStatus);
    }

    private String truncateContent(String content, int maxLen) {
        if (content == null) return "";
        if (content.length() <= maxLen) return content;
        return content.substring(0, maxLen) + "...";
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