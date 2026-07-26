package com.citydt.controller.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.citydt.constant.AuthConstants;
import com.citydt.model.dto.AiReplyResponseDto;
import com.citydt.model.dto.UpdateFeedbackStatusDto;
import com.citydt.model.entity.PublicFeedback;
import com.citydt.service.FeedbackService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Objects;

@RestController
@Validated
@RequestMapping("/api/admin/feedbacks")
public class FeedbackController {

    @Autowired
    private FeedbackService feedbackService;

    /**
     * 权限标识：admin:feedback:list
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public IPage<PublicFeedback> getFeedbacks(
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码必须大于等于 1") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "每页条数必须大于等于 1") int size,
            @RequestParam(required = false) String status) {
        return feedbackService.getFeedbacks(page, size, status);
    }

    /**
     * 权限标识：admin:feedback:update
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public PublicFeedback updateFeedbackStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateFeedbackStatusDto dto,
            @RequestAttribute(AuthConstants.REQUEST_ADMIN_USERNAME) String adminUser) {
        return feedbackService.updateFeedbackStatus(id, dto, Objects.requireNonNullElse(adminUser, "admin"));
    }

    /**
     * 权限标识：admin:feedback:ai-reply
     * 为工单生成AI回复建议
     */
    @PostMapping("/{id}/ai-reply")
    @PreAuthorize("hasRole('ADMIN')")
    public AiReplyResponseDto generateAIReply(
            @PathVariable @NotNull(message = "工单ID不能为空") Long id) {
        return feedbackService.generateAIReply(id);
    }
}
