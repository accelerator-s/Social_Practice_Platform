package com.sjtu.superadmin.controller;

import com.sjtu.superadmin.dto.OverviewTrendsResponse;
import com.sjtu.superadmin.dto.SuperadminOverviewResponse;
import com.sjtu.superadmin.service.SuperadminOverviewService;
import com.sjtu.superadmin.service.SuperadminOverviewTrendsService;
import com.sjtu.support.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/superadmin/overview")
public class SuperadminOverviewController {

    private final SuperadminOverviewService overview;
    private final SuperadminOverviewTrendsService trends;

    public SuperadminOverviewController(
        SuperadminOverviewService overview,
        SuperadminOverviewTrendsService trends
    ) {
        this.overview = overview;
        this.trends = trends;
    }

    @GetMapping
    public SuperadminOverviewResponse overview(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return overview.overview(currentUser);
    }

    @GetMapping("/trends")
    public OverviewTrendsResponse trends(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @RequestParam(defaultValue = "24") int hours,
        @RequestParam(defaultValue = "30") int days,
        @RequestParam(defaultValue = "6") int months
    ) {
        return trends.trends(currentUser, hours, days, months);
    }
}
