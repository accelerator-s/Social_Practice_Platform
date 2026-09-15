package com.sjtu.project.service;

import com.sjtu.project.domain.Project;
import com.sjtu.notification.domain.NotificationType;
import com.sjtu.notification.service.NotificationService;
import com.sjtu.notification.service.NotificationTemplates;
import com.sjtu.project.domain.ProjectLocation;
import com.sjtu.project.domain.ProjectReviewStatus;
import com.sjtu.project.dto.AdminProjectReviewResponse;
import com.sjtu.project.dto.AdminReviewStatsResponse;
import com.sjtu.project.dto.ProjectLocationDto;
import com.sjtu.outcome.domain.OutcomeReviewStatus;
import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.project.dto.ReviewDecisionRequest;
import com.sjtu.project.repository.ProjectLocationRepository;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.superadmin.domain.FlagStatus;
import com.sjtu.superadmin.repository.GovernanceFlagRepository;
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

// 审核台：送审项目的审阅、裁决与管理列表。
@Service
public class AdminProjectReviewService {

    private static final String DECISION_APPROVED = "approved";
    private static final String DECISION_REJECTED = "rejected";
    private static final List<ProjectReviewStatus> REVIEW_SCOPE = List.of(
        ProjectReviewStatus.SUBMITTED,
        ProjectReviewStatus.APPROVED,
        ProjectReviewStatus.REJECTED
    );

    private final ProjectRepository projects;
    private final ProjectLocationRepository locations;
    private final OutcomeRepository outcomes;
    private final UserRepository users;
    private final ProjectJson json;
    private final PermissionService permissions;
    private final NotificationService notifications;
    private final GovernanceFlagRepository governanceFlags;
    private final AuditLogService audit;

    public AdminProjectReviewService(
        ProjectRepository projects,
        ProjectLocationRepository locations,
        OutcomeRepository outcomes,
        UserRepository users,
        ProjectJson json,
        PermissionService permissions,
        NotificationService notifications,
        GovernanceFlagRepository governanceFlags,
        AuditLogService audit
    ) {
        this.projects = projects;
        this.locations = locations;
        this.outcomes = outcomes;
        this.users = users;
        this.json = json;
        this.permissions = permissions;
        this.notifications = notifications;
        this.governanceFlags = governanceFlags;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<AdminProjectReviewResponse> listReviews(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_REVIEW);
        return mapAll(projects.findByReviewStatusInOrderBySubmittedAtDesc(REVIEW_SCOPE));
    }

    @Transactional(readOnly = true)
    public AdminProjectReviewResponse getReview(AuthenticatedUser currentUser, Long id) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_REVIEW);
        Project project = load(id);
        return toResponse(project, locationsOf(project), ownerName(project.getOwnerId()));
    }

    @Transactional
    public AdminProjectReviewResponse decide(
        AuthenticatedUser currentUser,
        Long id,
        ReviewDecisionRequest request,
        String ip
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_REVIEW);
        String decision = request.decision() == null ? "" : request.decision().trim().toLowerCase();
        boolean approved = DECISION_APPROVED.equals(decision);
        boolean rejected = DECISION_REJECTED.equals(decision);
        String note = normalizeNote(request.note());
        if (!approved && !rejected) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_DECISION", "无效的审核裁决");
        }
        if (rejected && note == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "REVIEW_NOTE_REQUIRED", "驳回时必须填写审核意见");
        }
        Project project = loadForUpdate(id);
        if (project.getReviewStatus() != ProjectReviewStatus.SUBMITTED) {
            throw new BusinessException(HttpStatus.CONFLICT, "PROJECT_NOT_PENDING", "项目不在待审状态");
        }
        project.setReviewStatus(approved ? ProjectReviewStatus.APPROVED : ProjectReviewStatus.REJECTED);
        project.setReviewedAt(Instant.now());
        project.setReviewerId(currentUser.id());
        project.setReviewNote(note);
        Project saved = projects.save(project);
        Map<String, Object> params = rejected
            ? Map.of("projectName", saved.getName(), "note", note)
            : Map.of("projectName", saved.getName());
        notifications.create(
            saved.getOwnerId(),
            NotificationType.PROJECT,
            approved ? NotificationTemplates.PROJECT_REVIEW_APPROVED : NotificationTemplates.PROJECT_REVIEW_REJECTED,
            params,
            "project",
            saved.getId(),
            "project-review:" + saved.getId() + ":" + saved.getReviewedAt()
        );
        audit.record(
            currentUser.id(),
            currentUser.user().getName(),
            approved ? "project.approve" : "project.reject",
            "project",
            String.valueOf(saved.getId()),
            saved.getName(),
            ip
        );
        return toResponse(saved, locationsOf(saved), ownerName(saved.getOwnerId()));
    }

    @Transactional(readOnly = true)
    public List<AdminProjectReviewResponse> listManaged(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_MANAGE);
        return mapAll(projects.findAll());
    }

    @Transactional(readOnly = true)
    public AdminReviewStatsResponse reviewStats(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_REVIEW);
        long pendingProjects = projects.countByReviewStatus(ProjectReviewStatus.SUBMITTED);
        long pendingOutcomes = outcomes.countByReviewStatus(OutcomeReviewStatus.PENDING);
        long reviewedTotal = projects.countByReviewStatus(ProjectReviewStatus.APPROVED)
            + projects.countByReviewStatus(ProjectReviewStatus.REJECTED)
            + outcomes.countByReviewStatus(OutcomeReviewStatus.APPROVED)
            + outcomes.countByReviewStatus(OutcomeReviewStatus.REJECTED);
        return new AdminReviewStatsResponse(
            pendingProjects,
            pendingOutcomes,
            reviewedTotal,
            governanceFlags.countByStatus(FlagStatus.ACTIVE)
        );
    }

    private List<AdminProjectReviewResponse> mapAll(List<Project> list) {
        Map<Long, String> names = ownerNames(list);
        Map<Long, List<ProjectLocationDto>> locationsByProject = locationsFor(list);
        return list.stream()
            .map(p -> toResponse(
                p,
                locationsByProject.getOrDefault(p.getId(), List.of()),
                names.get(p.getOwnerId())
            ))
            .toList();
    }

    private Project load(Long id) {
        return projects.findById(id)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PROJECT_NOT_FOUND", "项目不存在"));
    }

    private Project loadForUpdate(Long id) {
        return projects.findByIdForUpdate(id)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PROJECT_NOT_FOUND",
                "项目不存在"));
    }

    private static String normalizeNote(String note) {
        if (note == null || note.isBlank()) return null;
        return note.trim();
    }

    private AdminProjectReviewResponse toResponse(
        Project project,
        List<ProjectLocationDto> projectLocations,
        String ownerName
    ) {
        return AdminProjectReviewResponse.from(
            project,
            projectLocations,
            ownerName,
            project.getContentMarkdown() == null ? "" : project.getContentMarkdown(),
            json.readStringList(project.getOutcomesPlanJson()),
            json.readObjectList(project.getScheduleJson())
        );
    }

    private List<ProjectLocationDto> locationsOf(Project project) {
        return ProjectLocationDto.list(locations.findByProjectIdOrderBySeqAsc(project.getId()));
    }

    private Map<Long, List<ProjectLocationDto>> locationsFor(List<Project> list) {
        if (list.isEmpty()) return Map.of();
        List<Long> ids = list.stream().map(Project::getId).toList();
        return locations.findByProjectIdInOrderByProjectIdAscSeqAsc(ids).stream()
            .collect(Collectors.groupingBy(
                ProjectLocation::getProjectId,
                Collectors.mapping(ProjectLocationDto::from, Collectors.toList())
            ));
    }

    private String ownerName(Long ownerId) {
        return users.findById(ownerId).map(User::getName).orElse(null);
    }

    private Map<Long, String> ownerNames(List<Project> list) {
        List<Long> ownerIds = list.stream().map(Project::getOwnerId).distinct().toList();
        return users.findAllById(ownerIds).stream()
            .collect(Collectors.toMap(User::getId, User::getName, (a, b) -> a));
    }
}
