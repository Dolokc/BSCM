package org.example.dto;

public record AiQueryResponse(String message, String model, Long conversationId) {
    public AiQueryResponse(String message, String model) {
        this(message, model, null);
    }
}
