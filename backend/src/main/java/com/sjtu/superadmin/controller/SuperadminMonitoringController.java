package com.sjtu.superadmin.controller;

import com.sjtu.superadmin.dto.MonitoringResponse;
import com.sjtu.superadmin.service.SuperadminMonitoringService;
import com.sjtu.support.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/superadmin/monitoring")
public class SuperadminMonitoringController {

    private final SuperadminMonitoringService monitoring;

    public SuperadminMonitoringController(SuperadminMonitoringService monitoring) {
        this.monitoring = monitoring;
    }

    @GetMapping
    public MonitoringResponse monitoring(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return monitoring.monitoring(currentUser);
    }
}
