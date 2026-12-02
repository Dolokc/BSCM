package org.example.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class JwtTokenServiceTest {
    private static final String SECRET = "unit-test-secret-with-at-least-32-chars";

    @Test
    void createsAndValidatesBearerToken() {
        JwtTokenService service = new JwtTokenService(SECRET, 60);
        String token = service.createToken(42L, "test_account");

        assertEquals(42L, service.parseUserId("Bearer " + token));
        assertNull(service.parseUserId("Bearer " + token + "tampered"));
        assertNull(service.parseUserId(token));
    }

    @Test
    void rejectsExpiredToken() {
        JwtTokenService service = new JwtTokenService(SECRET, 0);
        String token = service.createToken(42L, "test_account");

        assertNull(service.parseUserId("Bearer " + token));
    }
}
