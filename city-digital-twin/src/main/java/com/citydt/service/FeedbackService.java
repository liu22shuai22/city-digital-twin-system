package com.citydt.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.citydt.model.dto.AiReplyResponseDto;
import com.citydt.model.dto.UpdateFeedbackStatusDto;
import com.citydt.model.entity.PublicFeedback;

public interface FeedbackService {

    IPage<PublicFeedback> getFeedbacks(int page, int size, String status);

    PublicFeedback updateFeedbackStatus(Long id, UpdateFeedbackStatusDto dto, String adminUser);

    AiReplyResponseDto generateAIReply(Long feedbackId);
}
