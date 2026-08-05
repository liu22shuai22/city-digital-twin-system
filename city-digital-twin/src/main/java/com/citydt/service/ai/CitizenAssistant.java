package com.citydt.service.ai;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.UserMessage;

/**
 * 市民端 Agent（LangChain4j AiServices）。
 * 系统提示与历史由调用方写入 ChatMemory，再传入本轮用户消息。
 */
public interface CitizenAssistant {

    String chat(@MemoryId String memoryId, @UserMessage String userMessage);

    TokenStream chatStream(@MemoryId String memoryId, @UserMessage String userMessage);
}
