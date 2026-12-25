package com.sjtu.superadmin.service;

import com.sjtu.superadmin.dto.OverviewTrendsResponse;
import com.sjtu.superadmin.repository.RequestMetricBucketRepository;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

// 总览与监控共用相同的小时边界和补零规则。
@Component
class HourlyRequestMetrics {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter HOUR_LABEL = DateTimeFormatter.ofPattern("HH:00");
    private static final DateTimeFormatter DAY_HOUR_LABEL = DateTimeFormatter.ofPattern("MM-dd HH:00");
    private final RequestMetricBucketRepository metrics;

    HourlyRequestMetrics(RequestMetricBucketRepository metrics) {
        this.metrics = metrics;
    }

    // 请求与错误按小时聚合，尾端是当前小时（仍在累积，数值偏低属正常）。
    // 超过 24 小时的窗口跨天，标签带上日期避免重复。
    List<OverviewTrendsResponse.RequestPoint> load(int hours) {
        DateTimeFormatter label = hours == 24 ? HOUR_LABEL : DAY_HOUR_LABEL;
        ZonedDateTime currentHour = ZonedDateTime.now(ZONE).truncatedTo(ChronoUnit.HOURS);
        ZonedDateTime firstHour = currentHour.minusHours(hours - 1);
        Map<ZonedDateTime, long[]> byHour = new HashMap<>();
        for (Object[] row : metrics.sumRequestsAndErrorsGroupedByBucket(firstHour.toInstant())) {
            Instant bucketStart = (Instant) row[0];
            long requests = ((Number) row[1]).longValue();
            long errors = ((Number) row[2]).longValue();
            ZonedDateTime hour = bucketStart.atZone(ZONE).truncatedTo(ChronoUnit.HOURS);
            long[] sums = byHour.computeIfAbsent(hour, k -> new long[2]);
            sums[0] += requests;
            sums[1] += errors;
        }
        List<OverviewTrendsResponse.RequestPoint> points = new ArrayList<>(hours);
        for (int i = 0; i < hours; i++) {
            ZonedDateTime hour = firstHour.plusHours(i);
            long[] sums = byHour.getOrDefault(hour, new long[2]);
            points.add(new OverviewTrendsResponse.RequestPoint(label.format(hour), sums[0], sums[1]));
        }
        return points;
    }
}
