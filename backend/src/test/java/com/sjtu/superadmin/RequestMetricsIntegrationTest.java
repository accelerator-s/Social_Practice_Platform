package com.sjtu.superadmin;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.sjtu.superadmin.domain.RequestMetricBucket;
import com.sjtu.user.domain.Role;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

// 指标链路：过滤器采集 → 手动落库 → 监控与概览端点读出。
class RequestMetricsIntegrationTest extends SuperadminOpsTestSupport {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    @Test
    void requestsAreBucketedWithNormalizedPaths() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String root = loginCookie("root@sjtu.edu.cn");

        for (int i = 0; i < 3; i++) {
            assertThat(get("/api/results/999999", root).statusCode()).isEqualTo(404);
        }
        // 5xx 无法从正常业务稳定构造，直接向采集器记一笔错误样本。
        collector.record("/api/demo/{id}", 500, 120);
        collector.flushAll();

        List<RequestMetricBucket> buckets = metricBuckets.findAll();
        Optional<RequestMetricBucket> results = buckets.stream()
            .filter(b -> b.getPath().equals("/api/results/{id}"))
            .findFirst();
        assertThat(results).isPresent();
        assertThat(results.orElseThrow().getRequestCount()).isGreaterThanOrEqualTo(3);
        assertThat(results.orElseThrow().getErrorCount()).isZero();
        assertThat(results.orElseThrow().getP95Millis()).isGreaterThanOrEqualTo(0);

        RequestMetricBucket demo = buckets.stream()
            .filter(b -> b.getPath().equals("/api/demo/{id}"))
            .findFirst()
            .orElseThrow();
        assertThat(demo.getRequestCount()).isEqualTo(1);
        assertThat(demo.getErrorCount()).isEqualTo(1);
        assertThat(demo.getP95Millis()).isEqualTo(120);

        // 登录请求同样计入，且数字段被归一化，不存在裸 id 路径。
        assertThat(buckets).anyMatch(b -> b.getPath().equals("/api/auth/login"));
        assertThat(buckets).noneMatch(b -> b.getPath().contains("999999"));

        // 当日访问量按天累计。
        long flushed = buckets.stream().mapToLong(RequestMetricBucket::getRequestCount).sum();
        assertThat(visitStats.findByStatDate(LocalDate.now(ZONE)).orElseThrow().getVisits())
            .isEqualTo(flushed);
    }

    @Test
    void monitoringAggregatesTrafficAndEndpoints() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String root = loginCookie("root@sjtu.edu.cn");

        for (int i = 0; i < 3; i++) {
            get("/api/results/999999", root);
        }
        collector.record("/api/demo/{id}", 500, 900);
        collector.flushAll();

        JsonNode body = json(get("/api/superadmin/monitoring", root));
        JsonNode traffic = body.get("traffic");
        assertThat(traffic).hasSize(24);
        assertThat(traffic.get(0).get("time").asText()).matches("\\d{2}:00");
        long total = 0;
        for (JsonNode point : traffic) {
            total += point.get("requests").asLong();
        }
        assertThat(total).isGreaterThanOrEqualTo(4);

        JsonNode endpoints = body.get("endpoints");
        assertThat(endpoints.size()).isGreaterThanOrEqualTo(2);
        JsonNode demo = null;
        for (JsonNode endpoint : endpoints) {
            if ("/api/demo/{id}".equals(endpoint.get("path").asText())) demo = endpoint;
        }
        assertThat(demo).isNotNull();
        // 1 次请求 1 次错误 → 错误率 100%，p95 就是唯一样本。
        assertThat(demo.get("errRate").asDouble()).isEqualTo(100.0);
        assertThat(demo.get("requests").asLong()).isOne();
        assertThat(demo.get("errors").asLong()).isOne();
        long errors = 0;
        for (JsonNode point : traffic) errors += point.get("errors").asLong();
        assertThat(errors).isOne();
        assertThat(demo.get("p95").asInt()).isEqualTo(900);
        assertThat(demo.get("qps").asDouble()).isEqualTo(0.001);
    }

    @Test
    void idleMinuteDoesNotReuseAnOldPeak() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String root = loginCookie("root@sjtu.edu.cn");
        RequestMetricBucket old = new RequestMetricBucket();
        old.setBucketStart(java.time.Instant.now().minusSeconds(3600));
        old.setPath("/api/demo");
        old.setRequestCount(100);
        metricBuckets.save(old);
        assertThat(json(get("/api/superadmin/overview", root)).get("requestsPerMin").asLong()).isZero();
    }

    @Test
    void overviewReflectsBucketsAndSessions() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String root = loginCookie("root@sjtu.edu.cn");

        get("/api/results/999999", root);
        collector.record("/api/demo/{id}", 500, 100);
        collector.flushAll();
        long flushed = metricBuckets.findAll().stream().mapToLong(RequestMetricBucket::getRequestCount).sum();

        JsonNode body = json(get("/api/superadmin/overview", root));
        // 刚登录的超管本人在线。
        assertThat(body.get("onlineUsers").asLong()).isGreaterThanOrEqualTo(1);
        assertThat(body.get("requestsPerMin").asLong()).isGreaterThanOrEqualTo(1);
        assertThat(body.get("activeAlerts").asLong()).isZero();
        assertThat(body.get("errorRate").asDouble()).isGreaterThan(0.0);
        assertThat(body.get("uptimeDays").asLong()).isGreaterThanOrEqualTo(0);
        assertThat(body.get("todayVisits").asLong()).isEqualTo(flushed);
    }
}
