package org.example.security;

import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtAuthenticationInterceptorTest {
    private static final String SECRET = "unit-test-secret-with-at-least-32-chars";

    private final JwtTokenService tokenService = new JwtTokenService(SECRET, 60);
    private final JwtAuthenticationInterceptor interceptor = new JwtAuthenticationInterceptor(tokenService);

    @Test
    void allowsLoginRequestWithoutToken() throws Exception {
        MockHttpServletRequest request = request("POST", "/api/user/login");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request, response, new Object()));
        assertNull(request.getAttribute(JwtAuthenticationInterceptor.USER_ID_ATTRIBUTE));
    }

    @Test
    void rejectsProtectedRequestWithoutToken() throws Exception {
        MockHttpServletRequest request = request("POST", "/api/comment/comment");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(HttpServletResponse.SC_UNAUTHORIZED, response.getStatus());
        assertEquals("Bearer", response.getHeader("WWW-Authenticate"));
    }

    @Test
    void storesUserIdForProtectedRequestWithValidToken() throws Exception {
        MockHttpServletRequest request = request("POST", "/api/comment/comment");
        request.addHeader("Authorization", "Bearer " + tokenService.createToken(42L, "test_account"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request, response, new Object()));
        assertEquals(42L, request.getAttribute(JwtAuthenticationInterceptor.USER_ID_ATTRIBUTE));
    }

    private MockHttpServletRequest request(String method, String path) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod(method);
        request.setRequestURI(path);
        return request;
    }
}
