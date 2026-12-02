package org.example.dto;

import java.time.LocalDateTime;

public record AiSessionResponse(
        Long id,
        String title,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
