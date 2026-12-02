package org.example.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.example.dto.Result;
import org.example.security.JwtAuthenticationInterceptor;
import org.example.service.FavoriteService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {
    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @GetMapping
    public Result list(HttpServletRequest request) {
        return Result.ok(favoriteService.listByUserId(currentUserId(request)));
    }

    @PostMapping("/{shopId}")
    public Result add(@PathVariable Long shopId, HttpServletRequest request) {
        favoriteService.add(currentUserId(request), shopId);
        return Result.ok();
    }

    @DeleteMapping("/{shopId}")
    public Result remove(@PathVariable Long shopId, HttpServletRequest request) {
        favoriteService.remove(currentUserId(request), shopId);
        return Result.ok();
    }

    private Long currentUserId(HttpServletRequest request) {
        return (Long) request.getAttribute(JwtAuthenticationInterceptor.USER_ID_ATTRIBUTE);
    }
}
