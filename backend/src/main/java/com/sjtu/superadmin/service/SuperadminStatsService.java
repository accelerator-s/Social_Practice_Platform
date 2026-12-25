package com.sjtu.superadmin.service;

import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.superadmin.domain.VisitStat;
import com.sjtu.superadmin.dto.RunStatsResponse;
import com.sjtu.superadmin.repository.RequestMetricBucketRepository;
import com.sjtu.superadmin.repository.VisitStatRepository;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import com.sjtu.user.repository.UserRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 运行统计：平台累计规模 + 近 6 个自然月的访问与新增用户。
// 访问量从指标上线才开始累计，更早的月份诚实为 0。
@Service
public class SuperadminStatsService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final int MONTHS = 6;

    private final UserRepository users;
    private final ProjectRepository projects;
    private final OutcomeRepository outcomes;
    private final VisitStatRepository visits;
    private final RequestMetricBucketRepository metrics;
    private final PermissionService permissions;

    public SuperadminStatsService(
        UserRepository users,
        ProjectRepository projects,
        OutcomeRepository outcomes,
        VisitStatRepository visits,
        RequestMetricBucketRepository metrics,
        PermissionService permissions
    ) {
        this.users = users;
        this.projects = projects;
        this.outcomes = outcomes;
        this.visits = visits;
        this.metrics = metrics;
        this.permissions = permissions;
    }

    @Transactional(readOnly = true)
    public RunStatsResponse stats(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.OPS_MONITOR);
        Instant todayStart = LocalDate.now(ZONE).atStartOfDay(ZONE).toInstant();
        RunStatsResponse.Totals totals = new RunStatsResponse.Totals(
            users.count(),
            projects.count(),
            outcomes.count(),
            metrics.sumRequestsSince(todayStart)
        );
        return new RunStatsResponse(totals, monthly());
    }

    private List<RunStatsResponse.MonthlyPoint> monthly() {
        YearMonth current = YearMonth.now(ZONE);
        YearMonth oldest = current.minusMonths(MONTHS - 1);
        Map<YearMonth, Long> visitsByMonth = new HashMap<>();
        for (VisitStat stat : visits.findByStatDateGreaterThanEqual(oldest.atDay(1))) {
            visitsByMonth.merge(YearMonth.from(stat.getStatDate()), stat.getVisits(), Long::sum);
        }
        List<RunStatsResponse.MonthlyPoint> points = new ArrayList<>(MONTHS);
        for (int i = 0; i < MONTHS; i++) {
            YearMonth month = oldest.plusMonths(i);
            Instant start = month.atDay(1).atStartOfDay(ZONE).toInstant();
            Instant end = month.plusMonths(1).atDay(1).atStartOfDay(ZONE).toInstant();
            points.add(new RunStatsResponse.MonthlyPoint(
                month.toString(),
                visitsByMonth.getOrDefault(month, 0L),
                users.countCreatedInRange(start, end),
                projects.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start, end),
                outcomes.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start, end)
            ));
        }
        return points;
    }
}
