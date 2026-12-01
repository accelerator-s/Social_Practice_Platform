package com.sjtu.superadmin.controller;

import com.sjtu.superadmin.dto.SuperadminUserDetailResponse;
import com.sjtu.superadmin.dto.SuperadminUserPageResponse;
import com.sjtu.superadmin.dto.UserStatusUpdateRequest;
import com.sjtu.superadmin.service.SuperadminUserService;
import com.sjtu.support.security.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/superadmin/users")
public class SuperadminUserController {

    private final SuperadminUserService users;

    public SuperadminUserController(SuperadminUserService users) {
        this.users = users;
    }

    @GetMapping
    public SuperadminUserPageResponse list(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @RequestParam(required = false) String query,
        @RequestParam(required = false) String role,
        @RequestParam(required = false) String status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return users.list(currentUser, query, role, status, page, size);
    }

    @GetMapping("/{userId}")
    public SuperadminUserDetailResponse detail(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long userId
    ) {
        return users.detail(currentUser, userId);
    }

    @PutMapping("/{userId}/status")
    public SuperadminUserDetailResponse updateStatus(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long userId,
        @Valid @RequestBody UserStatusUpdateRequest request,
        HttpServletRequest servletRequest
    ) {
        return users.updateStatus(currentUser, userId, request, servletRequest.getRemoteAddr());
    }
}
