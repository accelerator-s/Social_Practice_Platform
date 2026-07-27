package com.sjtu.superadmin.controller;

import com.sjtu.superadmin.dto.SuperadminOverviewResponse;
import com.sjtu.superadmin.service.SuperadminOverviewService;
import com.sjtu.support.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/superadmin/overview")
public class SuperadminOverviewController {

    private final SuperadminOverviewService overview;

    public SuperadminOverviewController(SuperadminOverviewService overview) {
        this.overview = overview;
    }

    @GetMapping
    public SuperadminOverviewResponse overview(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return overview.overview(currentUser);
    }
}
