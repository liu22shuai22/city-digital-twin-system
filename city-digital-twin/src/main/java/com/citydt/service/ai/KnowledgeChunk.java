package com.citydt.service.ai;

/**
 * 一条可检索的知识片段。
 */
public record KnowledgeChunk(String source, String title, String text) {

    public String displayText() {
        StringBuilder sb = new StringBuilder();
        if (title != null && !title.isBlank()) {
            sb.append(title.trim()).append('\n');
        }
        if (text != null) {
            sb.append(text.trim());
        }
        return sb.toString().trim();
    }
}
