package com.sjtu.superadmin;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.sjtu.superadmin.domain.RequestMetricBucket;
import com.sjtu.superadmin.domain.VisitStat;
import com.sjtu.user.domain.Role;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;

// 总览图表数据：请求/访问/新增用户三条趋势 + 审核状态分布。
class SuperadminOverviewTrendsIntegrationTest extends SuperadminOpsTestSupport {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter HOUR_LABEL = DateTimeFormatter.ofPattern("HH:00");
    private static final DateTimeFormatter DAY_HOUR_LABEL = DateTimeFormatter.ofPattern("MM-dd HH:00");

    @Test
    void trendsComputedFromData() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String root = loginCookie("root@sjtu.edu.cn");
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        long projectId = createApprovedProject(owner, admin);
        submitOutcome(owner, projectId, "趋势成果", "/img/record.jpg");

        Instant now = Instant.now().truncatedTo(ChronoUnit.MINUTES);
        insertBucket(now, 12, 3);
        // 25 小时前的桶不落在 24 小时窗口里。
        insertBucket(now.minus(25, ChronoUnit.HOURS), 99, 9);
        LocalDate today = LocalDate.now(ZONE);
        insertVisit(today, 30);
        insertVisit(today.minusDays(10), 20);
        // 31 天前的访问不落在 30 天窗口里。
        insertVisit(today.minusDays(31), 88);

        JsonNode body = json(get("/api/superadmin/overview/trends", root));

        JsonNode requestTrend = body.get("requestTrend");
        assertThat(requestTrend).hasSize(24);
        ZonedDateTime currentHour = ZonedDateTime.now(ZONE).truncatedTo(ChronoUnit.HOURS);
        assertThat(requestTrend.get(23).get("hour").asText()).isEqualTo(HOUR_LABEL.format(currentHour));
        long windowRequests = 0;
        long windowErrors = 0;
        for (JsonNode point : requestTrend) {
            windowRequests += point.get("requests").asLong();
            windowErrors += point.get("errors").asLong();
        }
        assertThat(windowRequests).isEqualTo(12);
        assertThat(windowErrors).isEqualTo(3);

        JsonNode visitTrend = body.get("visitTrend");
        assertThat(visitTrend).hasSize(30);
        assertThat(visitTrend.get(29).get("date").asText()).isEqualTo(today.toString());
        assertThat(visitTrend.get(29).get("visits").asLong()).isEqualTo(30);
        assertThat(visitTrend.get(19).get("visits").asLong()).isEqualTo(20);
        long windowVisits = 0;
        for (JsonNode point : visitTrend) {
            windowVisits += point.get("visits").asLong();
        }
        assertThat(windowVisits).isEqualTo(50);

        JsonNode userTrend = body.get("userTrend");
        assertThat(userTrend).hasSize(6);
        YearMonth current = YearMonth.now(ZONE);
        assertThat(userTrend.get(0).get("month").asText()).isEqualTo(current.minusMonths(5).toString());
        assertThat(userTrend.get(5).get("month").asText()).isEqualTo(current.toString());
        assertThat(userTrend.get(5).get("newUsers").asLong()).isEqualTo(3);
        assertThat(userTrend.get(0).get("newUsers").asLong()).isZero();

        JsonNode distribution = body.get("reviewDistribution");
        assertThat(distribution.get("projects").get("pending").asLong()).isZero();
        assertThat(distribution.get("projects").get("approved").asLong()).isEqualTo(1);
        assertThat(distribution.get("projects").get("rejected").asLong()).isZero();
        assertThat(distribution.get("outcomes").get("pending").asLong()).isEqualTo(1);
        assertThat(distribution.get("outcomes").get("approved").asLong()).isZero();
        assertThat(distribution.get("outcomes").get("rejected").asLong()).isZero();
    }

    @Test
    void emptyPlatformReturnsZeroSeries() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String root = loginCookie("root@sjtu.edu.cn");

        JsonNode body = json(get("/api/superadmin/overview/trends", root));
        assertThat(body.get("requestTrend")).hasSize(24);
        for (JsonNode point : body.get("requestTrend")) {
            assertThat(point.get("requests").asLong()).isZero();
            assertThat(point.get("errors").asLong()).isZero();
        }
        assertThat(body.get("visitTrend")).hasSize(30);
        for (JsonNode point : body.get("visitTrend")) {
            assertThat(point.get("visits").asLong()).isZero();
        }
        JsonNode userTrend = body.get("userTrend");
        assertThat(userTrend).hasSize(6);
        assertThat(userTrend.get(5).get("newUsers").asLong()).isEqualTo(1);
        JsonNode distribution = body.get("reviewDistribution");
        assertThat(distribution.get("projects").get("pending").asLong()).isZero();
        assertThat(distribution.get("outcomes").get("pending").asLong()).isZero();
    }

    @Test
    void rangeParamsWidenWindows() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String root = loginCookie("root@sjtu.edu.cn");

        Instant now = Instant.now().truncatedTo(ChronoUnit.MINUTES);
        insertBucket(now, 12, 3);
        // 25 小时前的桶在 48 小时窗口内。
        insertBucket(now.minus(25, ChronoUnit.HOURS), 99, 9);
        LocalDate today = LocalDate.now(ZONE);
        insertVisit(today, 30);
        // 31 天前的访问在 60 天窗口内。
        insertVisit(today.minusDays(31), 88);

        JsonNode body = json(get("/api/superadmin/overview/trends?hours=48&days=60&months=12", root));

        JsonNode requestTrend = body.get("requestTrend");
        assertThat(requestTrend).hasSize(48);
        ZonedDateTime currentHour = ZonedDateTime.now(ZONE).truncatedTo(ChronoUnit.HOURS);
        assertThat(requestTrend.get(47).get("hour").asText()).isEqualTo(DAY_HOUR_LABEL.format(currentHour));
        long windowRequests = 0;
        long windowErrors = 0;
        for (JsonNode point : requestTrend) {
            windowRequests += point.get("requests").asLong();
            windowErrors += point.get("errors").asLong();
        }
        assertThat(windowRequests).isEqualTo(111);
        assertThat(windowErrors).isEqualTo(12);

        JsonNode visitTrend = body.get("visitTrend");
        assertThat(visitTrend).hasSize(60);
        long windowVisits = 0;
        for (JsonNode point : visitTrend) {
            windowVisits += point.get("visits").asLong();
        }
        assertThat(windowVisits).isEqualTo(118);

        JsonNode userTrend = body.get("userTrend");
        assertThat(userTrend).hasSize(12);
        YearMonth current = YearMonth.now(ZONE);
        assertThat(userTrend.get(0).get("month").asText()).isEqualTo(current.minusMonths(11).toString());
        assertThat(userTrend.get(11).get("month").asText()).isEqualTo(current.toString());
        assertThat(userTrend.get(11).get("newUsers").asLong()).isEqualTo(1);

        // 白名单上界 168 小时可用，空档补零不影响长度。
        JsonNode wide = json(get("/api/superadmin/overview/trends?hours=168", root));
        assertThat(wide.get("requestTrend")).hasSize(168);
    }

    @Test
    void invalidRangeRejected() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String root = loginCookie("root@sjtu.edu.cn");

        for (String query : List.of("hours=25", "days=45", "months=7")) {
            HttpResponse<String> response = get("/api/superadmin/overview/trends?" + query, root);
            assertThat(response.statusCode()).isEqualTo(400);
            assertThat(json(response).get("error").asText()).isEqualTo("INVALID_RANGE");
        }
    }

    private void insertBucket(Instant bucketStart, int requests, int errors) {
        RequestMetricBucket bucket = new RequestMetricBucket();
        bucket.setBucketStart(bucketStart);
        bucket.setPath("/api/results");
        bucket.setRequestCount(requests);
        bucket.setErrorCount(errors);
        bucket.setTotalMillis(requests * 50L);
        bucket.setP95Millis(80);
        metricBuckets.save(bucket);
    }

    private void insertVisit(LocalDate date, long visits) {
        VisitStat stat = new VisitStat();
        stat.setStatDate(date);
        stat.setVisits(visits);
        visitStats.save(stat);
    }
}
