package com.sjtu.superadmin.service;

import com.sjtu.outcome.domain.Outcome;
import com.sjtu.outcome.domain.OutcomeReviewStatus;
import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.project.domain.Project;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.superadmin.domain.FlagStatus;
import com.sjtu.superadmin.domain.FlagSubjectType;
import com.sjtu.superadmin.domain.GovernanceFlag;
import com.sjtu.superadmin.repository.GovernanceFlagRepository;
import com.sjtu.support.security.SecurityRateLimit;
import com.sjtu.support.security.SecurityRateLimitRepository;
import com.sjtu.user.domain.User;
import com.sjtu.user.repository.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 治理规则扫描：按固定规则给账号与内容打异常标记，幂等 upsert。
// 规则只产出「待人工复核」的线索，不自动禁用或下架。
@Service
public class GovernanceScanService {

    private static final String LOGIN_LOCK_PREFIX = "login:email:";
    private static final Duration REJECTION_WINDOW = Duration.ofDays(30);
    private static final long REJECTION_THRESHOLD = 3;
    private static final Duration SUBMISSION_LOOKBACK = Duration.ofHours(24);
    private static final Duration SUBMISSION_WINDOW = Duration.ofMinutes(10);
    private static final int SUBMISSION_THRESHOLD = 5;

    private final GovernanceFlagRepository flags;
    private final SecurityRateLimitRepository rateLimits;
    private final OutcomeRepository outcomes;
    private final UserRepository users;
    private final ProjectRepository projects;

    public GovernanceScanService(
        GovernanceFlagRepository flags,
        SecurityRateLimitRepository rateLimits,
        OutcomeRepository outcomes,
        UserRepository users,
        ProjectRepository projects
    ) {
        this.flags = flags;
        this.rateLimits = rateLimits;
        this.outcomes = outcomes;
        this.users = users;
        this.projects = projects;
    }

    @Transactional
    public void scanOnce() {
        Instant now = Instant.now();
        scanLoginLocked(now);
        scanOutcomeRejections(now);
        scanRapidSubmissions(now);
        List<Outcome> pending = outcomes.findByReviewStatus(OutcomeReviewStatus.PENDING);
        scanExternalLinks(pending);
        // 放在用户规则之后，让本轮新增的账号标记也能带出其待审内容。
        scanFlaggedSubmitters(pending);
    }

    private void scanLoginLocked(Instant now) {
        for (SecurityRateLimit limit : rateLimits.findByRateKeyStartingWithAndLockedUntilAfter(LOGIN_LOCK_PREFIX, now)) {
            String email = limit.getRateKey().substring(LOGIN_LOCK_PREFIX.length());
            users.findByEmailIgnoreCase(email).ifPresent(user ->
                upsert(FlagSubjectType.USER, user.getId(), user.getName(), null,
                    "user.login-locked", "登录失败次数过多，触发锁定"));
        }
    }

    void recordLoginLock(String email) {
        users.findByEmailIgnoreCase(email).ifPresent(user ->
            upsert(FlagSubjectType.USER, user.getId(), user.getName(), null,
                "user.login-locked", "登录失败次数过多，触发锁定"));
    }

    private void scanOutcomeRejections(Instant now) {
        List<Object[]> rows = outcomes.countGroupedBySubmitterSince(
            OutcomeReviewStatus.REJECTED, now.minus(REJECTION_WINDOW), REJECTION_THRESHOLD);
        List<Long> submitterIds = rows.stream().map(row -> (Long) row[0]).toList();
        Map<Long, String> names = userNames(submitterIds);
        for (Long submitterId : submitterIds) {
            upsert(FlagSubjectType.USER, submitterId, names.getOrDefault(submitterId, "#" + submitterId), null,
                "user.outcome-rejections", "多次提交被驳回的成果");
        }
    }

    private void scanRapidSubmissions(Instant now) {
        Map<Long, List<Instant>> bySubmitter = outcomes.findBySubmittedAtAfter(now.minus(SUBMISSION_LOOKBACK))
            .stream()
            .collect(Collectors.groupingBy(
                Outcome::getSubmitterId,
                Collectors.mapping(Outcome::getSubmittedAt, Collectors.toList())
            ));
        List<Long> hit = bySubmitter.entrySet().stream()
            .filter(entry -> hasDenseWindow(entry.getValue()))
            .map(Map.Entry::getKey)
            .toList();
        Map<Long, String> names = userNames(hit);
        for (Long submitterId : hit) {
            upsert(FlagSubjectType.USER, submitterId, names.getOrDefault(submitterId, "#" + submitterId), null,
                "user.rapid-submissions", "短时间高频提交，疑似脚本");
        }
    }

    // 排序后滑窗：任意连续 5 次提交落在 10 分钟内即命中。
    private static boolean hasDenseWindow(List<Instant> times) {
        if (times.size() < SUBMISSION_THRESHOLD) return false;
        List<Instant> sorted = times.stream().sorted().toList();
        for (int i = 0; i + SUBMISSION_THRESHOLD - 1 < sorted.size(); i++) {
            Instant first = sorted.get(i);
            Instant last = sorted.get(i + SUBMISSION_THRESHOLD - 1);
            if (!last.isAfter(first.plus(SUBMISSION_WINDOW))) return true;
        }
        return false;
    }

    private void scanExternalLinks(List<Outcome> pending) {
        List<Outcome> hit = pending.stream().filter(GovernanceScanService::hasExternalLink).toList();
        Map<Long, String> projectNames = projectNames(hit);
        for (Outcome outcome : hit) {
            upsert(FlagSubjectType.CONTENT, outcome.getId(), outcome.getTitle(),
                projectNames.get(outcome.getProjectId()),
                "content.external-link", "含站外链接，需人工复核");
        }
    }

    // 站内资源都是相对路径，绝对 http(s) 地址一律视为站外链接。
    private static boolean hasExternalLink(Outcome outcome) {
        return isAbsoluteUrl(outcome.getUrl()) || containsAbsoluteUrl(outcome.getDescription());
    }

    private static boolean isAbsoluteUrl(String value) {
        if (value == null) return false;
        String lower = value.trim().toLowerCase();
        return lower.startsWith("http://") || lower.startsWith("https://");
    }

    private static boolean containsAbsoluteUrl(String value) {
        if (value == null) return false;
        String lower = value.toLowerCase();
        return lower.contains("http://") || lower.contains("https://");
    }

    private void scanFlaggedSubmitters(List<Outcome> pending) {
        Set<Long> flaggedUserIds = flags.findBySubjectTypeAndStatus(FlagSubjectType.USER, FlagStatus.ACTIVE)
            .stream()
            .map(GovernanceFlag::getSubjectId)
            .collect(Collectors.toCollection(HashSet::new));
        if (flaggedUserIds.isEmpty()) return;
        List<Outcome> hit = pending.stream()
            .filter(outcome -> flaggedUserIds.contains(outcome.getSubmitterId()))
            .toList();
        Map<Long, String> projectNames = projectNames(hit);
        for (Outcome outcome : hit) {
            upsert(FlagSubjectType.CONTENT, outcome.getId(), outcome.getTitle(),
                projectNames.get(outcome.getProjectId()),
                "content.flagged-submitter", "异常账号提交的内容");
        }
    }

    private void upsert(
        FlagSubjectType type,
        Long subjectId,
        String label,
        String context,
        String ruleKey,
        String reason
    ) {
        GovernanceFlag flag = flags.findBySubjectTypeAndSubjectIdAndRuleKey(type, subjectId, ruleKey).orElse(null);
        if (flag == null) {
            flag = new GovernanceFlag();
            flag.setSubjectType(type);
            flag.setSubjectId(subjectId);
            flag.setRuleKey(ruleKey);
            flag.setStatus(FlagStatus.ACTIVE);
            flag.setDetectedAt(Instant.now());
        } else if (flag.getStatus() == FlagStatus.HANDLED) {
            // 处置后再次命中说明问题复发，翻回 active 重新计时。
            flag.setStatus(FlagStatus.ACTIVE);
            flag.setDetectedAt(Instant.now());
            flag.setHandledAt(null);
            flag.setHandledBy(null);
        }
        flag.setSubjectLabel(truncate(label, 200));
        flag.setContextLabel(truncate(context, 200));
        flag.setReason(reason);
        flags.save(flag);
    }

    private Map<Long, String> userNames(List<Long> ids) {
        return users.findAllById(ids).stream()
            .collect(Collectors.toMap(User::getId, User::getName, (a, b) -> a));
    }

    private Map<Long, String> projectNames(List<Outcome> list) {
        List<Long> ids = list.stream().map(Outcome::getProjectId).distinct().toList();
        return projects.findAllById(ids).stream()
            .collect(Collectors.toMap(Project::getId, Project::getName, (a, b) -> a));
    }

    private static String truncate(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }
}
