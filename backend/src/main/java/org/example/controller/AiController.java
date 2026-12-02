package org.example.controller;

import org.example.dto.AiQueryRequest;
import org.example.dto.AiQueryResponse;
import org.example.dto.AiSessionCreateRequest;
import org.example.dto.AiSessionMessageRequest;
import org.example.dto.NearbyShop;
import org.example.integration.AmapWebServiceClient;
import org.example.dto.Result;
import org.example.security.JwtAuthenticationInterceptor;
import org.example.service.AiConversationService;
import org.example.util.AiQueryUtil;
import org.example.util.AiShopSearchIntent;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
public class AiController {
    private final AiQueryUtil aiQueryUtil;
    private final AmapWebServiceClient amapWebServiceClient;
    private final AiConversationService aiConversationService;

    @Autowired
    public AiController(
            AiQueryUtil aiQueryUtil,
            AmapWebServiceClient amapWebServiceClient,
            AiConversationService aiConversationService
    ) {
        this.aiQueryUtil = aiQueryUtil;
        this.amapWebServiceClient = amapWebServiceClient;
        this.aiConversationService = aiConversationService;
    }

    /** Kept for existing unit callers; real HTTP requests use the overload below. */
    public AiController(AiQueryUtil aiQueryUtil, AmapWebServiceClient amapWebServiceClient) {
        this(aiQueryUtil, amapWebServiceClient, null);
    }

    @PostMapping("/query")
    public Result query(
            @RequestBody(required = false) AiQueryRequest request,
            HttpServletRequest httpRequest
    ) {
        return queryInternal(request, httpRequest);
    }

    public Result query(AiQueryRequest request) {
        return queryInternal(request, null);
    }

    @GetMapping("/sessions")
    public Result listSessions(HttpServletRequest request) {
        return Result.ok(aiConversationService.listSessions(currentUserId(request)));
    }

    @PostMapping("/sessions")
    public Result createSession(
            @RequestBody(required = false) AiSessionCreateRequest sessionRequest,
            HttpServletRequest request
    ) {
        return Result.ok(aiConversationService.createSession(currentUserId(request), sessionRequest));
    }

    @GetMapping("/sessions/{sessionId}/messages")
    public Result listMessages(@PathVariable Long sessionId, HttpServletRequest request) {
        return Result.ok(aiConversationService.listMessages(currentUserId(request), sessionId));
    }

    @PostMapping("/sessions/{sessionId}/messages")
    public Result sendMessage(
            @PathVariable Long sessionId,
            @RequestBody(required = false) AiSessionMessageRequest messageRequest,
            HttpServletRequest request
    ) {
        return Result.ok(aiConversationService.sendMessage(
                currentUserId(request), sessionId, messageRequest));
    }

    @DeleteMapping("/sessions/{sessionId}")
    public Result deleteSession(@PathVariable Long sessionId, HttpServletRequest request) {
        aiConversationService.deleteSession(currentUserId(request), sessionId);
        return Result.ok();
    }

    private Result queryInternal(AiQueryRequest request, HttpServletRequest httpRequest) {
        if (request == null || request.message() == null || request.message().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "AI 查询内容不能为空");
        }
        if (request.message().length() > 4000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "AI 查询内容不能超过 4000 字");
        }
        validateLocation(request);

        try {
            List<NearbyShop> nearbyShops = loadNearbyShops(request);
            Long userId = httpRequest == null
                    ? null
                    : (Long) httpRequest.getAttribute(JwtAuthenticationInterceptor.USER_ID_ATTRIBUTE);
            if (aiConversationService != null && userId != null) {
                return Result.ok(aiConversationService.query(userId, request, nearbyShops));
            }
            String answer = aiQueryUtil.query(request.message(), nearbyShops);
            return Result.ok(new AiQueryResponse(answer, aiQueryUtil.getModel()));
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI 服务暂时不可用，请稍后重试",
                    exception
            );
        }
    }

    private Long currentUserId(HttpServletRequest request) {
        Long userId = request == null
                ? null
                : (Long) request.getAttribute(JwtAuthenticationInterceptor.USER_ID_ATTRIBUTE);
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "登录状态已失效，请重新登录");
        }
        return userId;
    }

    private List<NearbyShop> loadNearbyShops(AiQueryRequest request) {
        if (!request.hasLocation()) {
            return List.of();
        }

        int radius = request.radius() == null ? 5000 : request.radius();
        String type = request.type() == null ? "all" : request.type().trim().toLowerCase();
        return switch (type) {
            case "food" -> amapWebServiceClient.searchNearbyFoodShops(
                    request.longitude(), request.latitude(), radius);
            case "drink" -> amapWebServiceClient.searchNearbyShops(
                    request.longitude(), request.latitude(), radius);
            case "", "all" -> AiShopSearchIntent.inferAmapTypes(request.message())
                    .map(types -> amapWebServiceClient.searchNearbyShopsByTypes(
                            request.longitude(), request.latitude(), radius, types))
                    .orElseGet(() -> amapWebServiceClient.searchNearbyFoodAndDrinkShops(
                            request.longitude(), request.latitude(), radius));
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "店铺类型只能是 food、drink 或 all"
            );
        };
    }

    private void validateLocation(AiQueryRequest request) {
        if (!request.hasLocation()) {
            return;
        }
        if (request.longitude() == null || request.latitude() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "经度和纬度必须同时提供");
        }
        if (request.longitude() < -180 || request.longitude() > 180
                || request.latitude() < -90 || request.latitude() > 90) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "经纬度参数无效");
        }
        int radius = request.radius() == null ? 5000 : request.radius();
        if (radius < 1 || radius > 50000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "搜索半径必须在 1-50000 米之间");
        }
    }
}
