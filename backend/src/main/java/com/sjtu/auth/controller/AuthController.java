package com.sjtu.auth.controller;

import com.sjtu.auth.dto.LoginRequest;
import com.sjtu.auth.dto.LoginResponse;
import com.sjtu.auth.dto.OkResponse;
import com.sjtu.auth.dto.PasswordResetCodeRequest;
import com.sjtu.auth.dto.PasswordResetRequest;
import com.sjtu.auth.dto.PasswordResetStartResponse;
import com.sjtu.auth.dto.RegisterRequest;
import com.sjtu.auth.dto.RegisterResponse;
import com.sjtu.auth.dto.VerifyEmailRequest;
import com.sjtu.auth.dto.VerifyEmailResponse;
import com.sjtu.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public RegisterResponse register(
        @Valid @RequestBody RegisterRequest request,
        HttpServletRequest servletRequest
    ) {
        return authService.register(request, servletRequest);
    }

    @PostMapping("/email/verify")
    public VerifyEmailResponse verifyEmail(
        @Valid @RequestBody VerifyEmailRequest request,
        HttpServletRequest servletRequest
    ) {
        return authService.verifyEmail(request, servletRequest);
    }

    @PostMapping("/password/reset-request")
    public PasswordResetStartResponse requestPasswordReset(
        @Valid @RequestBody PasswordResetCodeRequest request,
        HttpServletRequest servletRequest
    ) {
        return authService.requestPasswordReset(request, servletRequest);
    }

    @PostMapping("/password/reset")
    public OkResponse resetPassword(
        @Valid @RequestBody PasswordResetRequest request,
        HttpServletRequest servletRequest
    ) {
        return authService.resetPassword(request, servletRequest);
    }

    @PostMapping("/login")
    public LoginResponse login(
        @Valid @RequestBody LoginRequest request,
        HttpServletRequest servletRequest,
        HttpServletResponse response
    ) {
        return authService.login(request, servletRequest, response);
    }

    @PostMapping("/logout")
    public OkResponse logout(HttpServletRequest request, HttpServletResponse response) {
        authService.logout(request, response);
        return OkResponse.success();
    }
}
