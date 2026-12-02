package org.example.dto;

public record AiQueryRequest(
        String message,
        Double longitude,
        Double latitude,
        Integer radius,
        String type,
        String conversationId
) {
    public AiQueryRequest(String message, Double longitude, Double latitude, Integer radius, String type) {
        this(message, longitude, latitude, radius, type, null);
    }

    public boolean hasLocation() {
        return longitude != null || latitude != null;
    }
}
