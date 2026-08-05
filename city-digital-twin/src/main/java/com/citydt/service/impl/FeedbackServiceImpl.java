package com.citydt.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.citydt.mapper.AdminOperationLogMapper;
import com.citydt.mapper.PublicFeedbackMapper;
import com.citydt.model.dto.AiChatMessageDto;
import com.citydt.model.dto.AiChatRequestDto;
import com.citydt.model.dto.AiChatResponseDto;
import com.citydt.model.dto.AiReplyResponseDto;
import com.citydt.model.dto.UpdateFeedbackStatusDto;
import com.citydt.model.entity.PublicFeedback;
import com.citydt.service.AiChatService;
import com.citydt.service.FeedbackService;
import com.citydt.service.LogService;
import com.citydt.websocket.FeedbackWebSocketService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class FeedbackServiceImpl implements FeedbackService {
    private static final Map<String, String> ALLOWED_STATUS_TRANSITIONS = Map.of(
            "open", "reviewed",
            "reviewed", "closed"
    );

    private static final String AI_REPLY_SYSTEM_PROMPT = """
            你是城市数字孪生平台的管理员助手，负责根据市民反馈内容生成友好、专业的回复。
            
            回复要求：
            1. 语气友好礼貌，首先表达感谢
            2. 明确表示已收到市民的反馈内容
            3. 说明相关部门将采取的跟进措施
            4. 保持简洁，不超过150字
            5. 使用中文口语化表达，避免生硬
            """;

    @Autowired
    private PublicFeedbackMapper feedbackMapper;

    @Autowired
    private LogService logService;

    @Autowired
    private FeedbackWebSocketService feedbackWebSocketService;

    @Autowired
    private AiChatService aiChatService;

    @Override
    public IPage<PublicFeedback> getFeedbacks(int page, int size, String status) {
        Page<PublicFeedback> pageParam = new Page<>(page, size);
        return feedbackMapper.selectFeedbacksByStatus(pageParam, status);
    }

    @Override
    @Transactional
    public PublicFeedback updateFeedbackStatus(Long id, UpdateFeedbackStatusDto dto, String adminUser) {
        PublicFeedback feedback = feedbackMapper.selectById(id);
        if (feedback == null) {
            throw new IllegalArgumentException("反馈不存在: " + id);
        }

        String oldStatus = feedback.getStatus();
        validateStatusTransition(oldStatus, dto.getStatus());
        
        UpdateWrapper<PublicFeedback> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", id).set("status", dto.getStatus());
        if (dto.getResultDesc() != null && !dto.getResultDesc().isBlank()) {
            updateWrapper.set("result_desc", dto.getResultDesc());
        }
        feedbackMapper.update(null, updateWrapper);

        logService.logOperation(adminUser, "UPDATE_FEEDBACK_STATUS", "public_feedback", id,
                "Updated feedback status from " + oldStatus + " to " + dto.getStatus());

        if (feedback.getUserId() != null) {
            feedbackWebSocketService.notifyFeedbackStatusChanged(
                    feedback.getUserId(),
                    feedback.getId(),
                    feedback.getContent(),
                    dto.getStatus(),
                    adminUser
            );
        }

        return feedback;
    }

    private void validateStatusTransition(String currentStatus, String targetStatus) {
        if (currentStatus == null || targetStatus == null) {
            throw new IllegalArgumentException("反馈状态不能为空");
        }
        if (currentStatus.equals(targetStatus)) {
            return;
        }

        String nextStatus = ALLOWED_STATUS_TRANSITIONS.get(currentStatus);
        if (!targetStatus.equals(nextStatus)) {
            throw new IllegalArgumentException(
                    "反馈状态仅支持按 open -> reviewed -> closed 顺序流转");
        }
    }

    @Override
    public AiReplyResponseDto generateAIReply(Long feedbackId) {
        PublicFeedback feedback = feedbackMapper.selectById(feedbackId);
        if (feedback == null) {
            throw new IllegalArgumentException("反馈不存在: " + feedbackId);
        }

        // 构建用户消息：市民反馈内容
        StringBuilder userContent = new StringBuilder();
        userContent.append("市民反馈：").append(feedback.getContent());
        if (feedback.getAddress() != null && !feedback.getAddress().isBlank()) {
            userContent.append("\n位置：").append(feedback.getAddress());
        }
        if (feedback.getCategory() != null && !feedback.getCategory().isBlank()) {
            userContent.append("\n分类：").append(feedback.getCategory());
        }

        AiChatMessageDto message = new AiChatMessageDto();
        message.setRole("user");
        message.setContent(userContent.toString());

        List<AiChatMessageDto> messages = new ArrayList<>();
        messages.add(message);

        AiChatRequestDto request = new AiChatRequestDto();
        request.setMessages(messages);
        request.setSystemPrompt(AI_REPLY_SYSTEM_PROMPT);  // 使用管理员助手系统提示词

        AiChatResponseDto response = aiChatService.chat(request, null, "internal:feedback", false);

        AiReplyResponseDto result = new AiReplyResponseDto();
        result.setContent(response.getContent());
        result.setModel(response.getModel());
        result.setFeedbackId(feedbackId);

        return result;
    }
}
