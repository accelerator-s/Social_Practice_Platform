package com.sjtu.superadmin;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.sjtu.superadmin.domain.RequestMetricBucket;
import com.sjtu.superadmin.domain.VisitStat;
import com.sjtu.user.domain.Role;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;

// 运行统计：累计规模 + 近 6 个自然月的访问与新增用户。
class SuperadminStatsIntegrationTest extends SuperadminOpsTestSupport {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    @Test
    void totalsAndMonthlySeriesComputedFromData() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String root = loginCookie("root@sjtu.edu.cn");
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        long projectId = createApprovedProject(owner, admin);
        submitOutcome(owner, projectId, "统计成果", "/img/record.jpg");

        // 当日请求量来自分钟桶；月度访问量来自按天累计的 visit_stats。
        insertBucket(12);
        insertVisit(LocalDate.now(ZONE), 30);
        insertVisit(LocalDate.now(ZONE).minusMonths(1), 20);
        insertVisit(LocalDate.now(ZONE).minusMonths(7), 99);

        JsonNode body = json(get("/api/superadmin/stats", root));
        JsonNode totals = body.get("totals");
        assertThat(totals.get("users").asLong()).isEqualTo(3);
        assertThat(totals.get("projects").asLong()).isEqualTo(1);
        assertThat(totals.get("results").asLong()).isEqualTo(1);
        assertThat(totals.get("visitsToday").asLong()).isEqualTo(12);

        JsonNode monthly = body.get("monthly");
        assertThat(monthly).hasSize(6);
        YearMonth current = YearMonth.now(ZONE);
        // 从旧到新排列，最后一项是当前月。
        assertThat(monthly.get(0).get("month").asText()).isEqualTo(current.minusMonths(5).toString());
        assertThat(monthly.get(5).get("month").asText()).isEqualTo(current.toString());
        assertThat(monthly.get(5).get("visits").asLong()).isEqualTo(30);
        assertThat(monthly.get(5).get("newUsers").asLong()).isEqualTo(3);
        assertThat(monthly.get(5).get("newProjects").asLong()).isOne();
        assertThat(monthly.get(5).get("newResults").asLong()).isOne();
        assertThat(monthly.get(4).get("newProjects").asLong()).isZero();
        assertThat(monthly.get(4).get("newResults").asLong()).isZero();
        assertThat(monthly.get(4).get("visits").asLong()).isEqualTo(20);
        assertThat(monthly.get(4).get("newUsers").asLong()).isZero();
        // 7 个月前的访问不落在窗口里。
        long windowVisits = 0;
        for (JsonNode point : monthly) {
            windowVisits += point.get("visits").asLong();
        }
        assertThat(windowVisits).isEqualTo(50);
    }

    @Test
    void emptyPlatformReturnsZeroSeries() throws Exception {
        createUser("root@sjtu.edu.cn", "超管", Role.SUPERADMIN);
        String root = loginCookie("root@sjtu.edu.cn");

        JsonNode body = json(get("/api/superadmin/stats", root));
        assertThat(body.get("totals").get("users").asLong()).isEqualTo(1);
        assertThat(body.get("totals").get("projects").asLong()).isZero();
        assertThat(body.get("totals").get("results").asLong()).isZero();
        assertThat(body.get("totals").get("visitsToday").asLong()).isZero();
        JsonNode monthly = body.get("monthly");
        assertThat(monthly).hasSize(6);
        for (int i = 0; i < 5; i++) {
            assertThat(monthly.get(i).get("visits").asLong()).isZero();
            assertThat(monthly.get(i).get("newUsers").asLong()).isZero();
        }
        assertThat(monthly.get(5).get("newUsers").asLong()).isEqualTo(1);
    }

    private void insertBucket(int requests) {
        RequestMetricBucket bucket = new RequestMetricBucket();
        bucket.setBucketStart(Instant.now().truncatedTo(ChronoUnit.MINUTES));
        bucket.setPath("/api/results");
        bucket.setRequestCount(requests);
        bucket.setErrorCount(0);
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
