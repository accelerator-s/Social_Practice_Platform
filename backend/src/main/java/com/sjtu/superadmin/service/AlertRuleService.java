package com.sjtu.superadmin.service;

import com.sjtu.superadmin.domain.AlertLevel;
import com.sjtu.superadmin.domain.AlertStatus;
import com.sjtu.superadmin.domain.OpsAlert;
import com.sjtu.superadmin.repository.AuditLogRepository;
import com.sjtu.superadmin.repository.OpsAlertRepository;
import com.sjtu.superadmin.repository.RequestMetricBucketRepository;
import com.sjtu.support.config.OpsProperties;
import com.sjtu.support.security.SecurityRateLimitRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 告警规则评估：命中即按 dedupe_key 幂等落一条告警。
// 状态机只有 firing/acknowledged/silenced 三态，条件消失不自动 resolved，
// 由人工确认收口；确认/静默超过 refire 窗口后再命中会翻回 firing。
@Service
public class AlertRuleService {

    private static final String LOGIN_LOCK_PREFIX = "login:email:";

    private final OpsAlertRepository alerts;
    private final RequestMetricBucketRepository metrics;
    private final SecurityRateLimitRepository rateLimits;
    private final OpsProperties properties;
    private final AuditLogService audit;
    private final AuditLogRepository auditLogs;

    public AlertRuleService(
        OpsAlertRepository alerts,
        RequestMetricBucketRepository metrics,
        SecurityRateLimitRepository rateLimits,
        OpsProperties properties,
        AuditLogService audit,
        AuditLogRepository auditLogs
    ) {
        this.alerts = alerts;
        this.metrics = metrics;
        this.rateLimits = rateLimits;
        this.properties = properties;
        this.audit = audit;
        this.auditLogs = auditLogs;
    }

    @Transactional
    public void evaluateOnce() {
        Instant now = Instant.now();
        Instant cutoff = now.minus(properties.alertWindow());
        evaluateErrorRate(cutoff);
        evaluateEndpointLatency(cutoff);
        evaluateLoginLocks(now);
        evaluateUploadAnomalies(cutoff);
    }

    private void evaluateErrorRate(Instant cutoff) {
        long requests = metrics.sumRequestsSince(cutoff);
        if (requests == 0) return;
        long errors = metrics.sumErrorsSince(cutoff);
        double rate = errors * 100.0 / requests;
        if (rate > properties.errorRateThreshold()) {
            fire(AlertLevel.CRITICAL,
                String.format("全局错误率 %.1f%% 超过阈值 %.1f%%", rate, properties.errorRateThreshold()),
                "request-metrics",
                "alert:error-rate");
        }
    }

    private void evaluateEndpointLatency(Instant cutoff) {
        for (Object[] row : metrics.aggregateByPathSince(cutoff)) {
            String path = (String) row[0];
            long count = ((Number) row[1]).longValue();
            int p95 = ((Number) row[3]).intValue();
            if (count >= properties.p95MinRequests() && p95 > properties.p95Threshold()) {
                fire(AlertLevel.WARNING,
                    "接口 " + path + " P95 延迟 " + p95 + "ms 超过阈值 " + properties.p95Threshold() + "ms",
                    "request-metrics",
                    "alert:p95:" + path);
            }
        }
    }

    private void evaluateLoginLocks(Instant now) {
        long locked = rateLimits.countByRateKeyStartingWithAndLockedUntilAfter(LOGIN_LOCK_PREFIX, now);
        if (locked >= properties.loginLockThreshold()) {
            fire(AlertLevel.WARNING,
                "当前有 " + locked + " 个账号因登录失败被锁定",
                "login-protection",
                "alert:login-locks");
        }
    }

    void fireLoginLock(String account) {
        fire(AlertLevel.WARNING,
            "账号 " + account + " 因登录失败次数过多被锁定",
            "login-protection",
            "alert:login-lock:" + account);
    }

    private void evaluateUploadAnomalies(Instant cutoff) {
        long rejected = auditLogs.countByActionAndCreatedAtAfter(UploadAnomalyRecorder.ACTION, cutoff);
        if (rejected >= properties.uploadRejectThreshold()) {
            fire(AlertLevel.WARNING,
                "时间窗内文件上传被拒 " + rejected + " 次，可能存在异常上传行为",
                "upload-guard",
                "alert:upload-anomaly");
        }
    }

    private void fire(AlertLevel level, String title, String source, String dedupeKey) {
        Instant now = Instant.now();
        // 与人工处置共用行锁，避免定时扫描覆盖刚刚确认或静默的状态。
        OpsAlert alert = alerts.findByDedupeKeyForUpdate(dedupeKey).orElse(null);
        if (alert == null) {
            alert = new OpsAlert();
            alert.setLevel(level);
            alert.setTitle(title);
            alert.setSource(source);
            alert.setDedupeKey(dedupeKey);
            alert.setStatus(AlertStatus.FIRING);
            alert.setFirstFiredAt(now);
            alert.setLastFiredAt(now);
            alerts.save(alert);
            audit.record(null, AuditLogService.SYSTEM_ACTOR, "alert.fire",
                "alert", String.valueOf(alert.getId()), title, null);
            return;
        }
        alert.setLastFiredAt(now);
        alert.setTitle(title);
        if (alert.getStatus() != AlertStatus.FIRING
            && alert.getStatusChangedAt() != null
            && alert.getStatusChangedAt().isBefore(now.minus(properties.refireWindow()))) {
            alert.setStatus(AlertStatus.FIRING);
            alert.setStatusChangedAt(now);
            alert.setStatusChangedBy(null);
            audit.record(null, AuditLogService.SYSTEM_ACTOR, "alert.fire",
                "alert", String.valueOf(alert.getId()), title, null);
        }
        alerts.save(alert);
    }
}
