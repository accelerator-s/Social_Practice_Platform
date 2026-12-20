package com.sjtu.outcome.service;

import com.sjtu.outcome.domain.Outcome;
import com.sjtu.notification.domain.NotificationType;
import com.sjtu.notification.service.NotificationService;
import com.sjtu.notification.service.NotificationTemplates;
import com.sjtu.outcome.domain.OutcomeReviewStatus;
import com.sjtu.outcome.dto.AdminOutcomeReviewResponse;
import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.outcome.repository.ReviewHistoryRepository;
import com.sjtu.project.domain.Project;
import com.sjtu.project.dto.ReviewDecisionRequest;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.superadmin.service.AuditLogService;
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
    private final AuditLogService audit;
    private final ReviewHistoryRepository history;

    public AdminOutcomeReviewService(
        OutcomeRepository outcomes,
        ProjectRepository projects,
        UserRepository users,
        PermissionService permissions,
        NotificationService notifications,
        AuditLogService audit,
        ReviewHistoryRepository history
    ) {
        this.outcomes = outcomes;
        this.projects = projects;
        this.users = users;
        this.permissions = permissions;
        this.notifications = notifications;
        this.audit = audit;
        this.history = history;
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
    public AdminOutcomeReviewResponse decide(
        AuthenticatedUser currentUser,
        Long id,
        Integer expected,
        ReviewDecisionRequest request,
        String ip
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.OUTCOME_REVIEW);
        String decision = request.decision() == null ? "" : request.decision().trim().toLowerCase();
        boolean approved = DECISION_APPROVED.equals(decision);
        boolean rejected = DECISION_REJECTED.equals(decision);
        String note = normalizeNote(request.note());
        if (!approved && !rejected) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_DECISION",
                "无效的审核裁决");
        }
        if (rejected && note == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "REVIEW_NOTE_REQUIRED",
                "驳回时必须填写审核意见");
        }
        Outcome outcome = loadForUpdate(id);
        if (expected != null && outcome.getRevision() != expected) {
            throw new BusinessException(HttpStatus.CONFLICT, "OUTCOME_VERSION_CONFLICT", "成果已更新，请核对最新版后再审核");
        }
        if (outcome.getReviewStatus() != OutcomeReviewStatus.PENDING) {
            throw new BusinessException(HttpStatus.CONFLICT, "OUTCOME_NOT_PENDING",
                "成果不在待审状态");
        }
        outcome.setReviewStatus(approved ? OutcomeReviewStatus.APPROVED : OutcomeReviewStatus.REJECTED);
        outcome.setReviewedAt(Instant.now());
        outcome.setReviewerId(currentUser.id());
        outcome.setReviewNote(note);
        Outcome saved = outcomes.save(outcome);
        history.append("outcome", saved.getId(), saved.getTitle(), decision, currentUser.id(),
            currentUser.user().getName(), saved.getReviewedAt(), note, saved.getRevision());
        Project project = projects.findById(saved.getProjectId()).orElse(null);
        String projectName = project == null ? "" : project.getName();
        if (approved && project != null) {
            // 公开目录的"有成果"标志由审核通过的成果事实驱动。
            project.setHasResults(true);
        }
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
        audit.record(
            currentUser.id(),
            currentUser.user().getName(),
            approved ? "outcome.approve" : "outcome.reject",
            "outcome",
            String.valueOf(saved.getId()),
            saved.getTitle(),
            ip
        );
        return toResponse(saved);
    }

    private Outcome load(Long id) {
        return outcomes.findById(id)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "OUTCOME_NOT_FOUND",
                "成果不存在"));
    }

    private Outcome loadForUpdate(Long id) {
        return outcomes.findByIdForUpdate(id)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "OUTCOME_NOT_FOUND",
                "成果不存在"));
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
