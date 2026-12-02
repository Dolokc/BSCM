package org.example.dto;

public record MenuItem(
        Long id,
        String name,
        String introduction,
        Integer status,
        String type
) {
}
