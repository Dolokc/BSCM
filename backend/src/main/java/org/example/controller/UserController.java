package org.example.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.example.dto.AuthResponse;
import org.example.dto.LoginRequest;
import org.example.dto.RegisterRequest;
import org.example.dto.Result;
import org.example.dto.UserView;
import org.example.security.JwtAuthenticationInterceptor;
import org.example.service.UserService;
import org.example.security.JwtTokenService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
public class UserController {
    private final UserService userService;
    private final JwtTokenService jwtTokenService;

    public UserController(UserService userService, JwtTokenService jwtTokenService) {
        this.userService = userService;
        this.jwtTokenService = jwtTokenService;
    }

    @PostMapping("/login")
    public Result login(@RequestBody LoginRequest request) {
        var user = userService.login(request);
        return Result.ok(new AuthResponse(jwtTokenService.createToken(user.getId(), user.getAccount()), UserView.from(user)));
    }

    @RequestMapping(value = "/register", method = {RequestMethod.POST, RequestMethod.PUT})
    public Result register(@RequestBody RegisterRequest request) {
        var user = userService.register(request);
        return Result.ok(new AuthResponse(jwtTokenService.createToken(user.getId(), user.getAccount()), UserView.from(user)));
    }

    @GetMapping("/me")
    public Result me(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute(JwtAuthenticationInterceptor.USER_ID_ATTRIBUTE);
        return Result.ok(UserView.from(userService.findById(userId)));
    }
}
