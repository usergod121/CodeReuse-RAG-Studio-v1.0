package com.example.aicodehubbackend.auth.controller;

import com.example.aicodehubbackend.auth.model.dto.LoginRequest;
import com.example.aicodehubbackend.auth.model.dto.RegisterRequest;
import com.example.aicodehubbackend.auth.model.vo.CurrentUserResponse;
import com.example.aicodehubbackend.auth.model.vo.LoginResponse;
import com.example.aicodehubbackend.auth.service.AuthService;
import com.example.aicodehubbackend.common.constant.SecurityConstants;
import com.example.aicodehubbackend.common.exception.BusinessException;
import com.example.aicodehubbackend.common.result.Result;
import com.example.aicodehubbackend.common.result.ResultCode;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public Result<CurrentUserResponse> register(@RequestBody RegisterRequest request) {
        return Result.success(authService.register(request));
    }

    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody LoginRequest request) {
        return Result.success(authService.login(request));
    }

    @GetMapping("/me")
    public Result<CurrentUserResponse> me() {
        return Result.success(authService.currentUser());
    }

    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader(value = SecurityConstants.AUTHORIZATION_HEADER, required = false) String authorization) {
        if (!StringUtils.hasText(authorization) || !authorization.startsWith(SecurityConstants.TOKEN_PREFIX)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "missing or invalid authorization header");
        }
        authService.logout(authorization.substring(SecurityConstants.TOKEN_PREFIX.length()));
        return Result.success(null);
    }
}
