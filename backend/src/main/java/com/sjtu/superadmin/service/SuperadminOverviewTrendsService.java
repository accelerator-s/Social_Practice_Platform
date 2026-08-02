package com.sjtu.superadmin.service;

import com.sjtu.outcome.domain.OutcomeReviewStatus;
import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.project.domain.ProjectReviewStatus;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.superadmin.domain.VisitStat;
import com.sjtu.superadmin.dto.OverviewTrendsResponse;
import com.sjtu.superadmin.repository.RequestMetricBucketRepository;
import com.sjtu.superadmin.repository.VisitStatRepository;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import com.sjtu.user.repository.UserRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 运维总览图表数据：请求/访问/新增用户三条趋势 + 审核状态分布。
// 各序列从旧到新，末位是当前小时/今日/当月；访问量与请求量从指标上线才开始累计，更早的时段诚实为 0。
// 7 天档贴着分钟桶保留期（168h），最旧端可能已被清理任务删除，同样诚实补 0。
@Service
public class SuperadminOverviewTrendsService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter HOUR_LABEL = DateTimeFormatter.ofPattern("HH:00");
    private static final DateTimeFormatter DAY_HOUR_LABEL = DateTimeFormatter.ofPattern("MM-dd HH:00");
    private static final Set<Integer> HOURS_OPTIONS = Set.of(24, 48, 168);
    private static final Set<Integer> DAYS_OPTIONS = Set.of(30, 60, 90);
    private static final Set<Integer> MONTHS_OPTIONS = Set.of(6, 12);

    private final RequestMetricBucketRepository metrics;
    private final VisitStatRepository visits;
    private final UserRepository users;
    private final ProjectRepository projects;
    private final OutcomeRepository outcomes;
    private final PermissionService permissions;

    public SuperadminOverviewTrendsService(
        RequestMetricBucketRepository metrics,
        VisitStatRepository visits,
        UserRepository users,
        ProjectRepository projects,
        OutcomeRepository outcomes,
        PermissionService permissions
    ) {
        this.metrics = metrics;
        this.visits = visits;
        this.users = users;
        this.projects = projects;
        this.outcomes = outcomes;
        this.permissions = permissions;
    }

    @Transactional(readOnly = true)
    public OverviewTrendsResponse trends(AuthenticatedUser currentUser, int hours, int days, int months) {
        permissions.requirePermission(currentUser, PermissionKeys.OPS_MONITOR);
        if (!HOURS_OPTIONS.contains(hours) || !DAYS_OPTIONS.contains(days) || !MONTHS_OPTIONS.contains(months)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_RANGE", "时间范围参数不合法");
        }
        return new OverviewTrendsResponse(requestTrend(hours), visitTrend(days), userTrend(months), reviewDistribution());
    }

    // 请求与错误按小时聚合，尾端是当前小时（仍在累积，数值偏低属正常）。
    // 超过 24 小时的窗口跨天，标签带上日期避免重复。
    private List<OverviewTrendsResponse.RequestPoint> requestTrend(int hours) {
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

    // 每日访问量，缺日补 0；今日一行仍在累积。
    private List<OverviewTrendsResponse.VisitPoint> visitTrend(int days) {
        LocalDate today = LocalDate.now(ZONE);
        LocalDate first = today.minusDays(days - 1);
        Map<LocalDate, Long> byDate = new HashMap<>();
        for (VisitStat stat : visits.findByStatDateGreaterThanEqual(first)) {
            byDate.merge(stat.getStatDate(), stat.getVisits(), Long::sum);
        }
        List<OverviewTrendsResponse.VisitPoint> points = new ArrayList<>(days);
        for (int i = 0; i < days; i++) {
            LocalDate date = first.plusDays(i);
            points.add(new OverviewTrendsResponse.VisitPoint(date.toString(), byDate.getOrDefault(date, 0L)));
        }
        return points;
    }

    // 按自然月统计新增用户，逐月计数。
    private List<OverviewTrendsResponse.UserPoint> userTrend(int months) {
        YearMonth current = YearMonth.now(ZONE);
        YearMonth oldest = current.minusMonths(months - 1);
        List<OverviewTrendsResponse.UserPoint> points = new ArrayList<>(months);
        for (int i = 0; i < months; i++) {
            YearMonth month = oldest.plusMonths(i);
            Instant start = month.atDay(1).atStartOfDay(ZONE).toInstant();
            Instant end = month.plusMonths(1).atDay(1).atStartOfDay(ZONE).toInstant();
            points.add(new OverviewTrendsResponse.UserPoint(month.toString(), users.countCreatedInRange(start, end)));
        }
        return points;
    }

    // 项目不含草稿：草稿是负责人未送审的私有状态，不属于审核视角。
    private OverviewTrendsResponse.ReviewDistribution reviewDistribution() {
        OverviewTrendsResponse.StatusCounts projectCounts = new OverviewTrendsResponse.StatusCounts(
            projects.countByReviewStatus(ProjectReviewStatus.SUBMITTED),
            projects.countByReviewStatus(ProjectReviewStatus.APPROVED),
            projects.countByReviewStatus(ProjectReviewStatus.REJECTED)
        );
        OverviewTrendsResponse.StatusCounts outcomeCounts = new OverviewTrendsResponse.StatusCounts(
            outcomes.countByReviewStatus(OutcomeReviewStatus.PENDING),
            outcomes.countByReviewStatus(OutcomeReviewStatus.APPROVED),
            outcomes.countByReviewStatus(OutcomeReviewStatus.REJECTED)
        );
        return new OverviewTrendsResponse.ReviewDistribution(projectCounts, outcomeCounts);
    }
}
