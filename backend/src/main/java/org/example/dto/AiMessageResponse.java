package org.example.dto;

import java.time.LocalDateTime;

public record AiMessageResponse(
        Long id,
        String role,
        String content,
        LocalDateTime createdAt
) {
}
