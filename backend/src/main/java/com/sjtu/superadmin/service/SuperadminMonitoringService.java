package com.sjtu.superadmin.service;

import com.sjtu.superadmin.dto.MonitoringResponse;
import com.sjtu.superadmin.repository.RequestMetricBucketRepository;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SuperadminMonitoringService {

    private static final Duration ENDPOINT_WINDOW = Duration.ofMinutes(15);
    private static final int TOP_ENDPOINTS = 10;

    private final RequestMetricBucketRepository metrics;
    private final PermissionService permissions;
    private final HourlyRequestMetrics requests;

    public SuperadminMonitoringService(
        RequestMetricBucketRepository metrics, PermissionService permissions, HourlyRequestMetrics requests
    ) {
        this.requests = requests;
        this.metrics = metrics;
        this.permissions = permissions;
    }

    @Transactional(readOnly = true)
    public MonitoringResponse monitoring(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.OPS_MONITOR);
        List<MonitoringResponse.TrafficPoint> traffic = requests.load(24).stream()
            .map(point -> new MonitoringResponse.TrafficPoint(point.hour(), point.requests(), point.errors()))
            .toList();
        return new MonitoringResponse(traffic, endpoints());
    }

    // p95 取窗口内各分钟桶的最大值，宁可报高不报低。
    private List<MonitoringResponse.EndpointMetric> endpoints() {
        Instant cutoff = Instant.now().minus(ENDPOINT_WINDOW);
        double windowSeconds = ENDPOINT_WINDOW.toSeconds();
        List<MonitoringResponse.EndpointMetric> list = new ArrayList<>();
        for (Object[] row : metrics.aggregateByPathSince(cutoff)) {
            if (list.size() >= TOP_ENDPOINTS) break;
            String path = (String) row[0];
            long count = ((Number) row[1]).longValue();
            long errors = ((Number) row[2]).longValue();
            int p95 = ((Number) row[3]).intValue();
            double qps = Math.round(count * 1000.0 / windowSeconds) / 1000.0;
            double errRate = count == 0 ? 0 : Math.round(errors * 1000.0 / count) / 10.0;
            list.add(new MonitoringResponse.EndpointMetric(path, qps, p95, errRate, count, errors));
        }
        return list;
    }
}
