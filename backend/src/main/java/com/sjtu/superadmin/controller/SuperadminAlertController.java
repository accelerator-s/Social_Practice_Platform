package com.sjtu.superadmin.controller;

import com.sjtu.superadmin.dto.AlertStatusUpdateRequest;
import com.sjtu.superadmin.dto.OpsAlertResponse;
import com.sjtu.superadmin.service.SuperadminAlertService;
import com.sjtu.support.security.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/superadmin/alerts")
public class SuperadminAlertController {

    private final SuperadminAlertService alerts;

    public SuperadminAlertController(SuperadminAlertService alerts) {
        this.alerts = alerts;
    }

    @GetMapping
    public ResponseEntity<List<OpsAlertResponse>> list(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @RequestParam(required = false) String status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "100") int size
    ) {
        Page<OpsAlertResponse> result = alerts.list(currentUser, status, page, size);
        return ResponseEntity.ok()
            .header("X-Total-Count", Long.toString(result.getTotalElements()))
            .body(result.getContent());
    }

    @PutMapping("/{alertId}/status")
    public OpsAlertResponse updateStatus(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long alertId,
        @RequestBody AlertStatusUpdateRequest request,
        HttpServletRequest servletRequest
    ) {
        return alerts.updateStatus(currentUser, alertId, request, servletRequest.getRemoteAddr());
    }

    @PutMapping("/{alertId}/unlock-login")
    public OpsAlertResponse unlockLogin(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long alertId,
        HttpServletRequest servletRequest
    ) {
        return alerts.unlockLogin(currentUser, alertId, servletRequest.getRemoteAddr());
    }
}
