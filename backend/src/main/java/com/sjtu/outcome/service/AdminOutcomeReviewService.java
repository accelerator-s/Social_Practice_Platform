package com.sjtu.outcome.service;

import com.sjtu.outcome.domain.Outcome;
import com.sjtu.notification.domain.NotificationType;
import com.sjtu.notification.service.NotificationService;
import com.sjtu.notification.service.NotificationTemplates;
import com.sjtu.outcome.domain.OutcomeReviewStatus;
import com.sjtu.outcome.dto.AdminOutcomeReviewResponse;
import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.project.domain.Project;
import com.sjtu.project.dto.ReviewDecisionRequest;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import com.sjtu.user.domain.User;
import com.sjtu.user.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 成果审核台：裁决规则与项目审核一致，驳回必须附审核意见。
@Service
public class AdminOutcomeReviewService {

    private static final String DECISION_APPROVED = "approved";
    private static final String DECISION_REJECTED = "rejected";

    private final OutcomeRepository outcomes;
    private final ProjectRepository projects;
    private final UserRepository users;
    private final PermissionService permissions;
    private final NotificationService notifications;

    public AdminOutcomeReviewService(
        OutcomeRepository outcomes,
        ProjectRepository projects,
        UserRepository users,
        PermissionService permissions,
        NotificationService notifications
    ) {
        this.outcomes = outcomes;
        this.projects = projects;
        this.users = users;
        this.permissions = permissions;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public List<AdminOutcomeReviewResponse> listReviews(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.OUTCOME_REVIEW);
        List<Outcome> list = outcomes.findAllByOrderBySubmittedAtDesc();
        Map<Long, String> projectNames = projectNames(list);
        Map<Long, String> submitterNames = submitterNames(list);
        return list.stream()
            .map(o -> AdminOutcomeReviewResponse.from(
                o,
                projectNames.get(o.getProjectId()),
                submitterNames.get(o.getSubmitterId())
            ))
            .toList();
    }

    @Transactional(readOnly = true)
    public AdminOutcomeReviewResponse getReview(AuthenticatedUser currentUser, Long id) {
        permissions.requirePermission(currentUser, PermissionKeys.OUTCOME_REVIEW);
        return toResponse(load(id));
    }

    @Transactional
    public AdminOutcomeReviewResponse decide(AuthenticatedUser currentUser, Long id, ReviewDecisionRequest request) {
        permissions.requirePermission(currentUser, PermissionKeys.OUTCOME_REVIEW);
        String decision = request.decision() == null ? "" : request.decision().trim().toLowerCase();
        boolean approved = DECISION_APPROVED.equals(decision);
        boolean rejected = DECISION_REJECTED.equals(decision);
        String note = normalizeNote(request.note());
        if (!approved && !rejected) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_DECISION",
                "\u65e0\u6548\u7684\u5ba1\u6838\u88c1\u51b3");
        }
        if (rejected && note == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "REVIEW_NOTE_REQUIRED",
                "\u9a73\u56de\u65f6\u5fc5\u987b\u586b\u5199\u5ba1\u6838\u610f\u89c1");
        }
        Outcome outcome = loadForUpdate(id);
        if (outcome.getReviewStatus() != OutcomeReviewStatus.PENDING) {
            throw new BusinessException(HttpStatus.CONFLICT, "OUTCOME_NOT_PENDING",
                "\u6210\u679c\u4e0d\u5728\u5f85\u5ba1\u72b6\u6001");
        }
        outcome.setReviewStatus(approved ? OutcomeReviewStatus.APPROVED : OutcomeReviewStatus.REJECTED);
        outcome.setReviewedAt(Instant.now());
        outcome.setReviewerId(currentUser.id());
        outcome.setReviewNote(note);
        Outcome saved = outcomes.save(outcome);
        String projectName = projects.findById(saved.getProjectId()).map(Project::getName).orElse("");
        Map<String, Object> params = rejected
            ? Map.of("outcomeTitle", saved.getTitle(), "projectName", projectName, "note", note)
            : Map.of("outcomeTitle", saved.getTitle(), "projectName", projectName);
        notifications.create(
            saved.getSubmitterId(),
            NotificationType.OUTCOME,
            approved ? NotificationTemplates.OUTCOME_APPROVED : NotificationTemplates.OUTCOME_REJECTED,
            params,
            "project",
            saved.getProjectId(),
            "outcome-review:" + saved.getId() + ":" + saved.getReviewedAt()
        );
        return toResponse(saved);
    }

    private Outcome load(Long id) {
        return outcomes.findById(id)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "OUTCOME_NOT_FOUND",
                "\u6210\u679c\u4e0d\u5b58\u5728"));
    }

    private Outcome loadForUpdate(Long id) {
        return outcomes.findByIdForUpdate(id)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "OUTCOME_NOT_FOUND",
                "\u6210\u679c\u4e0d\u5b58\u5728"));
    }

    private static String normalizeNote(String note) {
        if (note == null || note.isBlank()) return null;
        return note.trim();
    }

    private AdminOutcomeReviewResponse toResponse(Outcome outcome) {
        String projectName = projects.findById(outcome.getProjectId()).map(Project::getName).orElse(null);
        String submitterName = users.findById(outcome.getSubmitterId()).map(User::getName).orElse(null);
        return AdminOutcomeReviewResponse.from(outcome, projectName, submitterName);
    }

    private Map<Long, String> projectNames(List<Outcome> list) {
        List<Long> ids = list.stream().map(Outcome::getProjectId).distinct().toList();
        return projects.findAllById(ids).stream()
            .collect(Collectors.toMap(Project::getId, Project::getName, (a, b) -> a));
    }

    private Map<Long, String> submitterNames(List<Outcome> list) {
        List<Long> ids = list.stream().map(Outcome::getSubmitterId).distinct().toList();
        return users.findAllById(ids).stream()
            .collect(Collectors.toMap(User::getId, User::getName, (a, b) -> a));
    }
}
