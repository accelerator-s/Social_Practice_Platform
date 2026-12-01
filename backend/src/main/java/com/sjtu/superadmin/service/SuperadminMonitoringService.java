package com.sjtu.superadmin.service;

import com.sjtu.superadmin.dto.MonitoringResponse;
import com.sjtu.superadmin.repository.RequestMetricBucketRepository;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SuperadminMonitoringService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter HOUR_LABEL = DateTimeFormatter.ofPattern("HH:00");
    private static final Duration ENDPOINT_WINDOW = Duration.ofMinutes(15);
    private static final int TOP_ENDPOINTS = 10;

    private final RequestMetricBucketRepository metrics;
    private final PermissionService permissions;

    public SuperadminMonitoringService(RequestMetricBucketRepository metrics, PermissionService permissions) {
        this.metrics = metrics;
        this.permissions = permissions;
    }

    @Transactional(readOnly = true)
    public MonitoringResponse monitoring(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.OPS_MONITOR);
        return new MonitoringResponse(traffic(), endpoints());
    }

    // 近 24 小时的请求量按小时聚合，尾端是当前小时（仍在累积，数值偏低属正常）。
    private List<MonitoringResponse.TrafficPoint> traffic() {
        ZonedDateTime currentHour = ZonedDateTime.now(ZONE).truncatedTo(ChronoUnit.HOURS);
        ZonedDateTime firstHour = currentHour.minusHours(23);
        Map<ZonedDateTime, Long> byHour = new HashMap<>();
        for (Object[] row : metrics.sumRequestsAndErrorsGroupedByBucket(firstHour.toInstant())) {
            Instant bucketStart = (Instant) row[0];
            long count = ((Number) row[1]).longValue();
            ZonedDateTime hour = bucketStart.atZone(ZONE).truncatedTo(ChronoUnit.HOURS);
            byHour.merge(hour, count, Long::sum);
        }
        List<MonitoringResponse.TrafficPoint> points = new ArrayList<>(24);
        for (int i = 0; i < 24; i++) {
            ZonedDateTime hour = firstHour.plusHours(i);
            points.add(new MonitoringResponse.TrafficPoint(
                HOUR_LABEL.format(hour),
                byHour.getOrDefault(hour, 0L)
            ));
        }
        return points;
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
            double qps = Math.round(count * 10.0 / windowSeconds) / 10.0;
            double errRate = count == 0 ? 0 : Math.round(errors * 1000.0 / count) / 10.0;
            list.add(new MonitoringResponse.EndpointMetric(path, qps, p95, errRate));
        }
        return list;
    }
}
