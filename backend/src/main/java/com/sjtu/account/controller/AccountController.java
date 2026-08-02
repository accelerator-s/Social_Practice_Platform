package com.sjtu.account.controller;

import com.sjtu.account.dto.AccountPasswordUpdateRequest;
import com.sjtu.account.dto.AccountProfileUpdateRequest;
import com.sjtu.account.dto.AccountProfileFieldUpdateRequest;
import com.sjtu.account.dto.AccountStatsResponse;
import com.sjtu.account.dto.AccountSetupRequest;
import com.sjtu.account.dto.AccountSetupPreviewResponse;
import com.sjtu.account.service.AccountService;
import com.sjtu.auth.dto.OkResponse;
import com.sjtu.superadmin.service.UploadAnomalyRecorder;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.user.dto.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/account")
public class AccountController {

    private final AccountService accountService;
    private final UploadAnomalyRecorder anomalies;

    public AccountController(AccountService accountService, UploadAnomalyRecorder anomalies) {
        this.accountService = accountService;
        this.anomalies = anomalies;
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return accountService.currentUser(currentUser);
    }

    @GetMapping("/stats")
    public AccountStatsResponse stats(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return accountService.stats(currentUser);
    }

    @PutMapping("/profile")
    public UserResponse updateProfile(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @RequestBody AccountProfileUpdateRequest request
    ) {
        return accountService.updateProfile(currentUser, request);
    }

    @PatchMapping("/profile/{field}")
    public UserResponse updateProfileField(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable String field,
        @RequestBody AccountProfileFieldUpdateRequest request
    ) {
        return accountService.updateProfileField(currentUser, field, request.value());
    }

    @GetMapping("/setup")
    public AccountSetupPreviewResponse setupPreview(
        @org.springframework.web.bind.annotation.RequestHeader("X-Profile-Setup-Code") String code,
        HttpServletRequest servletRequest
    ) {
        return accountService.setupPreview(code, servletRequest);
    }

    @PostMapping("/setup")
    public UserResponse completeSetup(
        @org.springframework.web.bind.annotation.RequestHeader("X-Profile-Setup-Code") String code,
        @RequestPart("profile") AccountSetupRequest profile,
        @RequestPart(value = "avatar", required = false) MultipartFile avatar,
        HttpServletRequest servletRequest
    ) {
        return accountService.completeSetup(code, profile, avatar, servletRequest);
    }

    @PostMapping("/avatar")
    public UserResponse updateAvatar(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @RequestPart("file") MultipartFile file,
        HttpServletRequest servletRequest
    ) {
        return anomalies.guard("avatar", currentUser.id(), currentUser.user().getName(),
            servletRequest.getRemoteAddr(),
            () -> accountService.updateAvatar(currentUser, file, servletRequest));
    }

    @DeleteMapping("/avatar")
    public UserResponse removeAvatar(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return accountService.removeAvatar(currentUser);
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
