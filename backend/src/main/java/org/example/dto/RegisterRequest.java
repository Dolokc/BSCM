package org.example.dto;

public record RegisterRequest(
        String nickname,
        String account,
        String phone,
        String password,
        String confirmPassword
) {
}
