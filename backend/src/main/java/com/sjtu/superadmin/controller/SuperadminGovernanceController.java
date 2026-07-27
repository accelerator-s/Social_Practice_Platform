package com.sjtu.superadmin.controller;

import com.sjtu.superadmin.dto.GovernanceDisposeResponse;
import com.sjtu.superadmin.dto.GovernanceResponse;
import com.sjtu.superadmin.service.SuperadminGovernanceService;
import com.sjtu.support.security.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/superadmin/governance")
public class SuperadminGovernanceController {

    private final SuperadminGovernanceService governance;

    public SuperadminGovernanceController(SuperadminGovernanceService governance) {
        this.governance = governance;
    }

    @GetMapping
    public GovernanceResponse list(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return governance.list(currentUser);
    }

    @PutMapping("/flags/{flagId}/dispose")
    public GovernanceDisposeResponse dispose(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long flagId,
        HttpServletRequest servletRequest
    ) {
        return governance.dispose(currentUser, flagId, servletRequest.getRemoteAddr());
    }
}
