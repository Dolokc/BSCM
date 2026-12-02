package org.example.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {
    @Test
    void hashesAndMatchesPasswordWithoutStoringPlaintext() {
        String hashed = PasswordUtil.hash("correct-password");

        assertTrue(hashed.startsWith("pbkdf2$"));
        assertTrue(PasswordUtil.matches("correct-password", hashed));
        assertFalse(PasswordUtil.matches("wrong-password", hashed));
        assertFalse(hashed.equals("correct-password"));
    }

    @Test
    void keepsCompatibilityWithLegacyDevelopmentPasswords() {
        assertTrue(PasswordUtil.matches("demo_password_123", "demo_password_123"));
        assertTrue(PasswordUtil.isLegacy("demo_password_123"));
    }
}
