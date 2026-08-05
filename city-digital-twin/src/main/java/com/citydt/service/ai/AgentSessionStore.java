package com.citydt.service.ai;

import com.citydt.model.dto.AiChatRequestDto;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 按 memoryId 保存单次 Agent 请求上下文（位置等），供 {@code @ToolMemoryId} 工具读取。
 */
@Component
public class AgentSessionStore {

    private final ConcurrentHashMap<String, AiChatRequestDto.LocationDto> locations = new ConcurrentHashMap<>();

    public void begin(String memoryId, AiChatRequestDto.LocationDto location) {
        if (memoryId == null || memoryId.isBlank()) {
            return;
        }
        if (location != null) {
            locations.put(memoryId, location);
        }
    }

    public AiChatRequestDto.LocationDto getLocation(String memoryId) {
        if (memoryId == null) {
            return null;
        }
        return locations.get(memoryId);
    }

    public void end(String memoryId) {
        if (memoryId != null) {
            locations.remove(memoryId);
        }
    }
}
