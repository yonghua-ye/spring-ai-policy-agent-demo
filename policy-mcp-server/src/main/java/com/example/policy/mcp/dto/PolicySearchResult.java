package com.example.policy.mcp.dto;

import org.springframework.ai.document.Document;

/**
 * 政策检索结果 DTO - 确保 content 字段正确返回
 */
public record PolicySearchResult(String id, String content, java.util.Map<String, Object> metadata) {

    public static PolicySearchResult from(Document doc) {
        String text = doc.getText() != null ? doc.getText() : "";
        // 提取 Original Text: 后的实际内容，与 spring-ai-multi-agent-demo 一致
        int marker = text.indexOf("Original Text:");
        String content = marker >= 0 ? text.substring(marker + "Original Text:".length()).trim() : text;
        return new PolicySearchResult(
                doc.getId(),
                content,
                doc.getMetadata() != null ? doc.getMetadata() : java.util.Map.of()
        );
    }
}
