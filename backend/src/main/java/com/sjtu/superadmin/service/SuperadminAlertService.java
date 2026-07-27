package com.sjtu.superadmin.service;

import com.sjtu.superadmin.domain.AlertStatus;
import com.sjtu.superadmin.domain.OpsAlert;
import com.sjtu.superadmin.dto.AlertStatusUpdateRequest;
import com.sjtu.superadmin.dto.OpsAlertResponse;
import com.sjtu.superadmin.repository.OpsAlertRepository;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 告警中心：列表与确认/静默。只有 firing 状态可以流转，处理动作记入审计。
@Service
public class SuperadminAlertService {

    private final OpsAlertRepository alerts;
    private final PermissionService permissions;
    private final AuditLogService audit;

    public SuperadminAlertService(
        OpsAlertRepository alerts,
        PermissionService permissions,
        AuditLogService audit
    ) {
        this.alerts = alerts;
        this.permissions = permissions;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<OpsAlertResponse> list(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.OPS_ALERT_MANAGE);
        return alerts.findTop100ByOrderByLastFiredAtDesc().stream()
            .map(OpsAlertResponse::from)
            .toList();
    }

    @Transactional
    public OpsAlertResponse updateStatus(
        AuthenticatedUser currentUser,
        Long alertId,
        AlertStatusUpdateRequest request,
        String ip
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.OPS_ALERT_MANAGE);
        AlertStatus next = parseStatus(request.status());
        OpsAlert alert = alerts.findByIdForUpdate(alertId)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "ALERT_NOT_FOUND", "告警不存在"));
        if (alert.getStatus() != AlertStatus.FIRING) {
            throw new BusinessException(HttpStatus.CONFLICT, "ALERT_NOT_FIRING", "告警不在触发状态");
        }
        alert.setStatus(next);
        alert.setStatusChangedAt(Instant.now());
        alert.setStatusChangedBy(currentUser.id());
        audit.record(
            currentUser.id(),
            currentUser.user().getName(),
            next == AlertStatus.ACKNOWLEDGED ? "alert.acknowledge" : "alert.silence",
            "alert",
            String.valueOf(alert.getId()),
            alert.getTitle(),
            ip
        );
        return OpsAlertResponse.from(alert);
    }

    private static AlertStatus parseStatus(String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase();
        return switch (normalized) {
            case "acknowledged" -> AlertStatus.ACKNOWLEDGED;
            case "silenced" -> AlertStatus.SILENCED;
            default -> throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_ALERT_STATUS", "无效的告警状态");
        };
    }
}
