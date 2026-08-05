package com.citydt.service;

import com.citydt.model.dto.AiChatRequestDto;
import com.citydt.model.dto.AiChatResponseDto;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface AiChatService {

    AiChatResponseDto chat(AiChatRequestDto request, Long userId, String clientIp, boolean authenticated);

    SseEmitter streamChat(AiChatRequestDto request, Long userId, String clientIp, boolean authenticated);
}
