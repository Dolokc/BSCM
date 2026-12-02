package org.example.dto;

public record AiKnowledgeDocument(
        String sourceType,
        String sourceId,
        String title,
        String content
) {
}
