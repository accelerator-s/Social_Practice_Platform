package com.sjtu.project.service;

import com.sjtu.activity.domain.Activity;
import com.sjtu.activity.domain.Registration;
import com.sjtu.activity.domain.RegistrationStatus;
import com.sjtu.activity.dto.ApplicationResponse;
import com.sjtu.activity.repository.ActivityRepository;
import com.sjtu.activity.repository.RegistrationRepository;
import com.sjtu.outcome.domain.Outcome;
import com.sjtu.outcome.domain.OutcomeReviewStatus;
import com.sjtu.outcome.dto.WorkspaceOutcomeResponse;
import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectReviewStatus;
import com.sjtu.project.domain.ProjectStage;
import com.sjtu.project.dto.ProjectMemberResponse;
import com.sjtu.project.dto.ProjectSaveRequest;
import com.sjtu.project.dto.WorkspaceProjectResponse;
import com.sjtu.project.dto.WorkspaceProjectStatsResponse;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkspaceProjectService {

    private final ProjectRepository projects;
    private final ActivityRepository activities;
    private final RegistrationRepository registrations;
    private final OutcomeRepository outcomes;
    private final ProjectJson json;
    private final PermissionService permissions;
    private final ProjectAccessService access;
    private final ProjectMemberViewService memberViews;

    public WorkspaceProjectService(
        ProjectRepository projects,
        ActivityRepository activities,
        RegistrationRepository registrations,
        OutcomeRepository outcomes,
        ProjectJson json,
        PermissionService permissions,
        ProjectAccessService access,
        ProjectMemberViewService memberViews
    ) {
        this.projects = projects;
        this.activities = activities;
        this.registrations = registrations;
        this.outcomes = outcomes;
        this.json = json;
        this.permissions = permissions;
        this.access = access;
        this.memberViews = memberViews;
    }

    @Transactional(readOnly = true)
    public List<WorkspaceProjectResponse> listMine(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_READ_OWN);
        return assemble(currentUser, access.listParticipating(currentUser.id()));
    }

    @Transactional(readOnly = true)
    public WorkspaceProjectStatsResponse stats(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_READ_OWN);
        List<Project> participating = access.listParticipating(currentUser.id());
        long ongoing = participating.stream().filter(project -> project.getStage() == ProjectStage.ONGOING).count();
        long pendingApplications = 0;
        long pendingOutcomes = 0;
        if (!participating.isEmpty()) {
            List<Long> participantIds = participating.stream().map(Project::getId).toList();
            List<Long> ownedIds = participating.stream()
                .filter(project -> project.getOwnerId().equals(currentUser.id()))
                .map(Project::getId)
                .toList();
            if (!ownedIds.isEmpty()) {
                List<Long> activityIds = activities.findByProjectIdInAndArchivedAtIsNullOrderByStartDateAsc(ownedIds)
                    .stream()
                    .map(Activity::getId)
                    .toList();
                if (!activityIds.isEmpty()) {
                    pendingApplications =
                        registrations.countByActivityIdInAndStatus(activityIds, RegistrationStatus.PENDING);
                }
            }
            pendingOutcomes = outcomes.countByProjectIdInAndReviewStatus(
                participantIds,
                OutcomeReviewStatus.PENDING
            );
        }
        return new WorkspaceProjectStatsResponse(
            participating.size(),
            ongoing,
            pendingApplications,
            pendingOutcomes
        );
    }

    @Transactional(readOnly = true)
    public WorkspaceProjectResponse getMine(AuthenticatedUser currentUser, Long id) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_READ_OWN);
        return toResponse(currentUser, access.requireParticipant(id, currentUser.id()));
    }

    @Transactional
    public WorkspaceProjectResponse create(AuthenticatedUser currentUser, ProjectSaveRequest request) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_CREATE);
        Project project = new Project();
        project.setOwnerId(currentUser.id());
        project.setReviewStatus(ProjectReviewStatus.DRAFT);
        project.setStage(ProjectStage.ONGOING);
        applyRequest(project, request);
        return toResponse(currentUser, projects.save(project));
    }

    @Transactional
    public WorkspaceProjectResponse update(
        AuthenticatedUser currentUser,
        Long id,
        ProjectSaveRequest request
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_UPDATE_OWN);
        Project project = access.requireOwner(id, currentUser.id());
        if (project.getReviewStatus() == ProjectReviewStatus.SUBMITTED) {
            throw new BusinessException(
                HttpStatus.CONFLICT,
                "PROJECT_UNDER_REVIEW",
                "项目审核中，不可编辑"
            );
        }
        if (project.getReviewStatus() == ProjectReviewStatus.APPROVED) {
            throw new BusinessException(
                HttpStatus.CONFLICT,
                "PROJECT_PUBLISHED",
                "项目已发布，不可直接编辑"
            );
        }
        applyRequest(project, request);
        return toResponse(currentUser, projects.save(project));
    }

    @Transactional
    public WorkspaceProjectResponse submit(AuthenticatedUser currentUser, Long id) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_SUBMIT);
        Project project = access.requireOwner(id, currentUser.id());
        if (project.getReviewStatus() != ProjectReviewStatus.DRAFT
            && project.getReviewStatus() != ProjectReviewStatus.REJECTED) {
            throw new BusinessException(
                HttpStatus.CONFLICT,
                "PROJECT_NOT_SUBMITTABLE",
                "当前状态不可提交审核"
            );
        }
        requireComplete(project);
        project.setReviewStatus(ProjectReviewStatus.SUBMITTED);
        project.setSubmittedAt(Instant.now());
        project.setReviewedAt(null);
        project.setReviewerId(null);
        project.setReviewNote(null);
        return toResponse(currentUser, projects.save(project));
    }

    // 申报材料齐全才允许送审；缺项不向前端罗列细节。
    private void requireComplete(Project project) {
        boolean incomplete = isBlank(project.getSummary())
            || isBlank(project.getProvince())
            || project.getCentroidLng() == null
            || project.getCentroidLat() == null
            || json.readObjectList(project.getContentJson()).isEmpty()
            || json.readStringList(project.getOutcomesPlanJson()).isEmpty()
            || json.readObjectList(project.getScheduleJson()).isEmpty();
        if (incomplete) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PROJECT_INCOMPLETE", "申报材料不完整");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private void applyRequest(Project project, ProjectSaveRequest request) {
        project.setName(request.name());
        project.setSummary(request.summary());
        project.setProvince(request.province());
        project.setAdcode(request.adcode());
        project.setCity(request.city());
        project.setCityAdcode(request.cityAdcode());
        applyCentroid(project, request.centroid());
        project.setCategory(request.category() == null ? 0 : request.category());
        project.setCover(request.cover());
        project.setContentJson(json.write(request.content()));
        project.setSchool(request.school());
        project.setScheduleJson(json.write(request.schedule()));
        project.setOutcomesPlanJson(json.write(request.outcomesPlan()));
    }

    private void applyCentroid(Project project, List<Double> centroid) {
        if (centroid == null || centroid.size() < 2) {
            project.setCentroidLng(null);
            project.setCentroidLat(null);
            return;
        }
        project.setCentroidLng(centroid.get(0));
        project.setCentroidLat(centroid.get(1));
    }

    private WorkspaceProjectResponse toResponse(AuthenticatedUser currentUser, Project project) {
        return assemble(currentUser, List.of(project)).get(0);
    }

    private List<WorkspaceProjectResponse> assemble(
        AuthenticatedUser currentUser,
        List<Project> projectList
    ) {
        if (projectList.isEmpty()) return List.of();
        List<Long> projectIds = projectList.stream().map(Project::getId).toList();
        Set<Long> ownedIds = projectList.stream()
            .filter(project -> project.getOwnerId().equals(currentUser.id()))
            .map(Project::getId)
            .collect(Collectors.toCollection(HashSet::new));

        List<Activity> projectActivities = activities.findByProjectIdInAndArchivedAtIsNullOrderByStartDateAsc(projectIds);
        Map<Long, Long> activityToProject = projectActivities.stream()
            .collect(Collectors.toMap(Activity::getId, Activity::getProjectId));
        Map<Long, List<ApplicationResponse>> applicationsByProject = new HashMap<>();
        if (!activityToProject.isEmpty() && !ownedIds.isEmpty()) {
            Set<Long> ownerActivityIds = activityToProject.entrySet().stream()
                .filter(entry -> ownedIds.contains(entry.getValue()))
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
            if (!ownerActivityIds.isEmpty()) {
                for (Registration registration
                    : registrations.findByActivityIdInOrderByCreatedAtAsc(ownerActivityIds)) {
                    applicationsByProject
                        .computeIfAbsent(activityToProject.get(registration.getActivityId()), key -> new ArrayList<>())
                        .add(ApplicationResponse.from(registration));
                }
            }
        }

        Map<Long, List<WorkspaceOutcomeResponse>> outcomesByProject = new HashMap<>();
        for (Outcome outcome : outcomes.findByProjectIdInOrderBySubmittedAtDesc(projectIds)) {
            outcomesByProject
                .computeIfAbsent(outcome.getProjectId(), key -> new ArrayList<>())
                .add(WorkspaceOutcomeResponse.from(outcome, currentUser.id()));
        }

        Map<Long, List<ProjectMemberResponse>> membersByProject = memberViews.forProjects(
            projectList,
            currentUser.id(),
            false
        );

        return projectList.stream()
            .map(project -> WorkspaceProjectResponse.from(
                project,
                project.getOwnerId().equals(currentUser.id()) ? "owner" : "member",
                json.readObjectList(project.getContentJson()),
                json.readObjectList(project.getScheduleJson()),
                json.readStringList(project.getOutcomesPlanJson()),
                membersByProject.getOrDefault(project.getId(), List.of()),
                applicationsByProject.getOrDefault(project.getId(), List.of()),
                outcomesByProject.getOrDefault(project.getId(), List.of())
            ))
            .toList();
    }
}
