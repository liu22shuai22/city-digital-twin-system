package com.citydt.service.ai;

import com.citydt.config.AiProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 系统知识 RAG：切块与词法检索（不依赖硅基 Embedding API）。
 */
class SystemKnowledgeServiceTest {

    private AiProperties aiProperties;
    private SystemKnowledgeService service;

    @BeforeEach
    void setUp() {
        aiProperties = new AiProperties();
        aiProperties.setApiKey("");
        aiProperties.getRag().setEnabled(true);
        aiProperties.getRag().setTopK(3);
        service = new SystemKnowledgeService(aiProperties);
        service.init();
    }

    @Test
    void loadsClasspathMarkdownChunks() {
        assertTrue(service.chunkCount() > 0, "应加载 resources/rag/*.md");
    }

    @Test
    void splitMarkdownKeepsHeadingChunks() {
        String md = """
                # 标题
                ## 提建议怎么走
                先选分类再标点提交。
                ## 投票
                每人每方案一次。
                """;
        List<KnowledgeChunk> chunks = SystemKnowledgeService.splitMarkdown("demo.md", md);
        assertTrue(chunks.size() >= 2);
        assertTrue(chunks.stream().anyMatch(c -> "提建议怎么走".equals(c.title())));
    }

    @Test
    void lexicalSearchHitsFeedbackQuery() {
        String result = service.search("怎么提建议投诉");
        assertTrue(result.contains("系统知识检索结果") || result.contains("提建议") || result.contains("投诉"),
                result);
        assertFalse(result.contains("知识库未检索到"), result);
    }

    @Test
    void lexicalSearchHitsNoDataFaq() {
        String result = service.search("附近为什么显示暂无数据");
        assertTrue(
                result.contains("暂无") || result.contains("街景") || result.contains("采样") || result.contains("定位"),
                result);
    }

    @Test
    void disabledRagReturnsHint() {
        aiProperties.getRag().setEnabled(false);
        String result = service.search("助手能做什么");
        assertTrue(result.contains("未启用"));
    }
}
