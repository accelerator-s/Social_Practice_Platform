package com.sjtu.superadmin.controller;

import com.sjtu.superadmin.dto.RunStatsResponse;
import com.sjtu.superadmin.service.SuperadminStatsService;
import com.sjtu.support.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/superadmin/stats")
public class SuperadminStatsController {

    private final SuperadminStatsService stats;

    public SuperadminStatsController(SuperadminStatsService stats) {
        this.stats = stats;
    }

    @GetMapping
    public RunStatsResponse stats(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return stats.stats(currentUser);
    }
}
