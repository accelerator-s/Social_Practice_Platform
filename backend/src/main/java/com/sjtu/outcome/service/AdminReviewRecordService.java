package com.sjtu.outcome.service;

import com.sjtu.outcome.domain.Outcome;
import com.sjtu.outcome.domain.OutcomeReviewStatus;
import com.sjtu.outcome.dto.ReviewRecordResponse;
import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectReviewStatus;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import com.sjtu.user.domain.User;
import com.sjtu.user.repository.UserRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 审核记录：合并项目与成果两类已裁决记录，按审核时间倒序。
@Service
public class AdminReviewRecordService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final ProjectRepository projects;
    private final OutcomeRepository outcomes;
    private final UserRepository users;
    private final PermissionService permissions;

    public AdminReviewRecordService(
        ProjectRepository projects,
        OutcomeRepository outcomes,
        UserRepository users,
        PermissionService permissions
    ) {
        this.projects = projects;
        this.outcomes = outcomes;
        this.users = users;
        this.permissions = permissions;
    }

    @Transactional(readOnly = true)
    public List<ReviewRecordResponse> listRecords(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_REVIEW);
        List<Project> reviewedProjects = projects.findByReviewStatusInOrderBySubmittedAtDesc(
                List.of(ProjectReviewStatus.APPROVED, ProjectReviewStatus.REJECTED))
            .stream()
            .filter(p -> p.getReviewedAt() != null)
            .toList();
        List<Outcome> reviewedOutcomes = outcomes.findByReviewStatusInOrderByReviewedAtDesc(
            List.of(OutcomeReviewStatus.APPROVED, OutcomeReviewStatus.REJECTED));

        Map<Long, String> reviewerNames = reviewerNames(reviewedProjects, reviewedOutcomes);

        List<Entry> entries = new ArrayList<>();
        for (Project p : reviewedProjects) {
            entries.add(new Entry(p.getReviewedAt(), new ReviewRecordResponse(
                "p-" + p.getId(),
                "project",
                p.getName(),
                p.getReviewStatus().apiValue(),
                reviewerNames.get(p.getReviewerId()),
                date(p.getReviewedAt()),
                p.getReviewNote()
            )));
        }
        for (Outcome o : reviewedOutcomes) {
            entries.add(new Entry(o.getReviewedAt(), new ReviewRecordResponse(
                "o-" + o.getId(),
                "outcome",
                o.getTitle(),
                o.getReviewStatus().apiValue(),
                reviewerNames.get(o.getReviewerId()),
                date(o.getReviewedAt()),
                o.getReviewNote()
            )));
        }
        return entries.stream()
            .sorted(Comparator.comparing(Entry::reviewedAt, Comparator.nullsLast(Comparator.reverseOrder())))
            .map(Entry::record)
            .toList();
    }

    private Map<Long, String> reviewerNames(List<Project> reviewedProjects, List<Outcome> reviewedOutcomes) {
        List<Long> ids = Stream.concat(
                reviewedProjects.stream().map(Project::getReviewerId),
                reviewedOutcomes.stream().map(Outcome::getReviewerId))
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        return users.findAllById(ids).stream()
            .collect(Collectors.toMap(User::getId, User::getName, (a, b) -> a));
    }

    private static String date(Instant instant) {
        return instant == null ? null : LocalDate.ofInstant(instant, ZONE).toString();
    }

    private record Entry(Instant reviewedAt, ReviewRecordResponse record) {
    }
}
