package org.example.dto;

public record MenuItemCreateRequest(
        String name,
        String introduction,
        String type
) {
}
