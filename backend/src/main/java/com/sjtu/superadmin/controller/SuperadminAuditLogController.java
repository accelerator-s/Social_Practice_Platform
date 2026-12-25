package com.sjtu.superadmin.controller;

import com.sjtu.superadmin.dto.AuditLogPageResponse;
import com.sjtu.superadmin.service.AuditLogService;
import com.sjtu.support.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/superadmin/audit-logs")
public class SuperadminAuditLogController {

    private final AuditLogService auditLogs;

    public SuperadminAuditLogController(AuditLogService auditLogs) {
        this.auditLogs = auditLogs;
    }

    @GetMapping
    public AuditLogPageResponse page(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @RequestParam(required = false) String action,
        @RequestParam(required = false) Long targetUserId,
        @RequestParam(required = false) String query,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "50") int size
    ) {
        return auditLogs.page(currentUser, action, targetUserId, query, page, size);
    }
}
