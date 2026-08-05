package com.citydt.service.ai;

import com.citydt.model.dto.AiChatRequestDto;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 按 memoryId 保存单次 Agent 请求上下文（位置、用户等），供 {@code @ToolMemoryId} 工具读取。
 */
@Component
public class AgentSessionStore {

    private final ConcurrentHashMap<String, AiChatRequestDto.LocationDto> locations = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> userIds = new ConcurrentHashMap<>();

    public void begin(String memoryId, AiChatRequestDto.LocationDto location) {
        begin(memoryId, location, null);
    }

    public void begin(String memoryId, AiChatRequestDto.LocationDto location, Long userId) {
        if (memoryId == null || memoryId.isBlank()) {
            return;
        }
        if (location != null) {
            locations.put(memoryId, location);
        }
        if (userId != null) {
            userIds.put(memoryId, userId);
        }
    }

    public AiChatRequestDto.LocationDto getLocation(String memoryId) {
        if (memoryId == null) {
            return null;
        }
        return locations.get(memoryId);
    }

    public Long getUserId(String memoryId) {
        if (memoryId == null) {
            return null;
        }
        return userIds.get(memoryId);
    }

    public void end(String memoryId) {
        if (memoryId != null) {
            locations.remove(memoryId);
            userIds.remove(memoryId);
        }
    }
}
