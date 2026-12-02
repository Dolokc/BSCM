package org.example.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

@Component
public class JwtAuthenticationInterceptor implements HandlerInterceptor {
    public static final String USER_ID_ATTRIBUTE = JwtAuthenticationInterceptor.class.getName() + ".userId";

    private final JwtTokenService jwtTokenService;

    public JwtAuthenticationInterceptor(JwtTokenService jwtTokenService) {
        this.jwtTokenService = jwtTokenService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (HttpMethod.OPTIONS.matches(request.getMethod()) || isPublicRequest(request)) {
            return true;
        }

        Long userId = jwtTokenService.parseUserId(request.getHeader("Authorization"));
        if (userId == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.setHeader("WWW-Authenticate", "Bearer");
            response.getWriter().write("{\"success\":false,\"errorMsg\":\"登录状态已失效，请重新登录\"}");
            return false;
        }

        request.setAttribute(USER_ID_ATTRIBUTE, userId);
        return true;
    }

    private boolean isPublicRequest(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if ("/api/user/login".equals(path) || "/api/user/register".equals(path)) {
            return true;
        }
        if ("GET".equalsIgnoreCase(request.getMethod())) {
            return path.startsWith("/api/recommendations/")
                    || "/api/comment/list".equals(path)
                    || path.matches("/api/comment/\\d+/comments");
        }
        return false;
    }
}
