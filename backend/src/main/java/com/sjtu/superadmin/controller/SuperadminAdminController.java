package com.sjtu.superadmin.controller;

import com.sjtu.superadmin.dto.AdminUserResponse;
import com.sjtu.superadmin.dto.PromoteAdminRequest;
import com.sjtu.superadmin.service.SuperadminAdminService;
import com.sjtu.support.security.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/superadmin/admins")
public class SuperadminAdminController {

    private final SuperadminAdminService adminService;

    public SuperadminAdminController(SuperadminAdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping
    public List<AdminUserResponse> listAdmins(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return adminService.listAdmins(currentUser);
    }

    @PostMapping
    public AdminUserResponse promoteAdmin(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @Valid @RequestBody PromoteAdminRequest request,
        HttpServletRequest servletRequest
    ) {
        return adminService.promoteAdmin(currentUser, request.userId(), servletRequest.getRemoteAddr());
    }

    @DeleteMapping("/{userId}")
    public AdminUserResponse revokeAdmin(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long userId,
        HttpServletRequest servletRequest
    ) {
        return adminService.revokeAdmin(currentUser, userId, servletRequest.getRemoteAddr());
    }
}