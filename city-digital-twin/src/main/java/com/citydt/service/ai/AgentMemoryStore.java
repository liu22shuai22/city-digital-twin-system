package com.citydt.service.ai;

import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 请求级 ChatMemory：每次对话用独立 memoryId，结束后移除。
 */
@Component
public class AgentMemoryStore {

    private final ConcurrentHashMap<Object, ChatMemory> memories = new ConcurrentHashMap<>();

    public ChatMemory getOrCreate(Object memoryId, int maxMessages) {
        return memories.computeIfAbsent(memoryId, id -> MessageWindowChatMemory.builder()
                .id(id)
                .maxMessages(Math.max(4, maxMessages))
                .build());
    }

    public void remove(Object memoryId) {
        if (memoryId != null) {
            memories.remove(memoryId);
        }
    }

    public ChatMemoryProvider provider(int maxMessages) {
        int max = Math.max(4, maxMessages);
        return memoryId -> getOrCreate(memoryId, max);
    }
}
