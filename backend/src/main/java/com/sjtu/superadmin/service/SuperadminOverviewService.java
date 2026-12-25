package com.sjtu.superadmin.service;

import com.sjtu.auth.repository.AuthSessionRepository;
import com.sjtu.superadmin.domain.AlertStatus;
import com.sjtu.superadmin.dto.SuperadminOverviewResponse;
import com.sjtu.superadmin.repository.OpsAlertRepository;
import com.sjtu.superadmin.repository.RequestMetricBucketRepository;
import com.sjtu.support.metrics.UptimeTracker;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SuperadminOverviewService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final Duration ONLINE_WINDOW = Duration.ofMinutes(15);
    private static final Duration ERROR_RATE_WINDOW = Duration.ofMinutes(15);

    private final AuthSessionRepository sessions;
    private final RequestMetricBucketRepository metrics;
    private final OpsAlertRepository alerts;
    private final UptimeTracker uptime;
    private final PermissionService permissions;

    public SuperadminOverviewService(
        AuthSessionRepository sessions,
        RequestMetricBucketRepository metrics,
        OpsAlertRepository alerts,
        UptimeTracker uptime,
        PermissionService permissions
    ) {
        this.sessions = sessions;
        this.metrics = metrics;
        this.alerts = alerts;
        this.uptime = uptime;
        this.permissions = permissions;
    }

    @Transactional(readOnly = true)
    public SuperadminOverviewResponse overview(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.OPS_MONITOR);
        Instant now = Instant.now();
        long onlineUsers = sessions.countOnlineUsers(now.minus(ONLINE_WINDOW), now);
        // 每分钟请求数取最近一个已落库的完整分钟桶，当前分钟还在内存里累积。
        Instant latestBucket = metrics.findLatestBucketStart();
        Instant previousMinute = now.truncatedTo(ChronoUnit.MINUTES).minus(1, ChronoUnit.MINUTES);
        long requestsPerMin = latestBucket == null || latestBucket.isBefore(previousMinute)
            ? 0 : metrics.sumRequestsAt(latestBucket);
        long activeAlerts = alerts.countByStatus(AlertStatus.FIRING);
        Instant errorCutoff = now.minus(ERROR_RATE_WINDOW);
        long requests = metrics.sumRequestsSince(errorCutoff);
        long errors = metrics.sumErrorsSince(errorCutoff);
        double errorRate = requests == 0 ? 0 : Math.round(errors * 1000.0 / requests) / 10.0;
        long uptimeDays = Duration.between(uptime.startedAt(), now).toDays();
        Instant todayStart = LocalDate.now(ZONE).atStartOfDay(ZONE).toInstant();
        long todayVisits = metrics.sumRequestsSince(todayStart);
        return new SuperadminOverviewResponse(
            onlineUsers, requestsPerMin, activeAlerts, errorRate, uptimeDays, todayVisits
        );
    }
}
