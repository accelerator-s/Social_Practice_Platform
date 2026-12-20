package com.sjtu.outcome.service;

import com.sjtu.outcome.domain.OutcomeType;
import com.sjtu.project.service.ProjectAccessService;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionService;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutcomeStatsService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private final JdbcTemplate jdbc;
    private final ProjectAccessService access;
    private final PermissionService permissions;

    public OutcomeStatsService(JdbcTemplate jdbc, ProjectAccessService access, PermissionService permissions) {
        this.jdbc = jdbc;
        this.access = access;
        this.permissions = permissions;
    }

    public record Author(String id, String name, int count) {}
    public record Stats(int total, int approved, int pending, int rejected, long fileBytes,
                        Map<String, Integer> types, List<Author> authors, Map<String, Integer> trend) {}

    @Transactional(readOnly = true)
    public Stats stats(AuthenticatedUser user, Long projectId) {
        permissions.requireAuthenticated(user);
        access.requireApproved(access.requireOwner(projectId, user.id()));
        Map<String, Integer> types = new LinkedHashMap<>();
        for (OutcomeType type : OutcomeType.values()) types.put(type.apiValue(), 0);
        Map<String, Integer> states = new LinkedHashMap<>();
        long bytes = jdbc.query("""
            select type, review_status, count(*) as n, coalesce(sum(resource_size),0) as bytes_used
            from outcomes where project_id = ? group by type, review_status
            """, rows -> {
                long total = 0;
                while (rows.next()) {
                    types.merge(OutcomeType.valueOf(rows.getString(1)).apiValue(), rows.getInt(3), Integer::sum);
                    states.merge(rows.getString(2), rows.getInt(3), Integer::sum);
                    total += rows.getLong(4);
                }
                return total;
            }, projectId);
        List<Author> authors = jdbc.query("""
            select u.id, u.name, count(*) as n from outcomes o join users u on u.id = o.submitter_id
            where o.project_id = ? group by u.id, u.name order by n desc, u.id
            """, (rs, i) -> new Author(rs.getString(1), rs.getString(2), rs.getInt(3)), projectId);
        // 只在趋势图计入重提和恢复。补齐没有提交的日期。
        LocalDate today = LocalDate.now(ZONE);
        Map<String, Integer> trend = new LinkedHashMap<>();
        for (int i = 29; i >= 0; i--) trend.put(today.minusDays(i).toString(), 0);
        jdbc.query("""
            select v.submitted_at from outcome_versions v join outcomes o on o.id = v.outcome_id
            where o.project_id = ? and v.submitted_at >= ?
            """, rs -> {
                String day = rs.getTimestamp(1).toInstant().atZone(ZONE).toLocalDate().toString();
                trend.computeIfPresent(day, (key, n) -> n + 1);
            }, projectId, java.sql.Timestamp.from(today.minusDays(29).atStartOfDay(ZONE).toInstant()));
        int approved = states.getOrDefault("APPROVED", 0);
        int pending = states.getOrDefault("PENDING", 0);
        int rejected = states.getOrDefault("REJECTED", 0);
        return new Stats(approved + pending + rejected, approved, pending, rejected, bytes, types, authors, trend);
    }
}
