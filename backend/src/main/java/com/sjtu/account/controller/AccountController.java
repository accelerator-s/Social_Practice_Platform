package com.sjtu.account.controller;

import com.sjtu.account.dto.AccountPasswordUpdateRequest;
import com.sjtu.account.dto.AccountStatsResponse;
import com.sjtu.account.service.AccountService;
import com.sjtu.auth.dto.OkResponse;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.user.dto.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/account")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return accountService.currentUser(currentUser);
    }

    @GetMapping("/stats")
    public AccountStatsResponse stats(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return accountService.stats(currentUser);
    }

    @PutMapping("/password")
    public OkResponse updatePassword(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @Valid @RequestBody AccountPasswordUpdateRequest request,
        HttpServletRequest servletRequest
    ) {
        return accountService.updatePassword(currentUser, request, servletRequest);
    }
}