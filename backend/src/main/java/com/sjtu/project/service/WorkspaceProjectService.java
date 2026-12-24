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
import com.sjtu.notification.domain.NotificationType;
import com.sjtu.notification.service.NotificationTemplates;
import com.sjtu.notification.service.ReviewerNotificationService;
import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectImageAsset;
import com.sjtu.project.domain.ProjectLocation;
import com.sjtu.project.domain.ProjectMembershipRequestType;
import com.sjtu.project.domain.ProjectMembershipStatus;
import com.sjtu.project.domain.ProjectReviewStatus;
import com.sjtu.project.domain.ProjectStage;
import com.sjtu.project.dto.ProjectLocationDto;
import com.sjtu.project.dto.ProjectMemberResponse;
import com.sjtu.project.dto.ProjectSubmissionRequest;
import com.sjtu.project.dto.WorkspaceProjectResponse;
import com.sjtu.project.dto.WorkspaceProjectStatsResponse;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.project.repository.ProjectLocationRepository;
import com.sjtu.project.repository.ProjectMembershipRepository;
import com.sjtu.project.repository.ProjectImageAssetRepository;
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
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
public class WorkspaceProjectService {

    private final ProjectRepository projects;
    private final ProjectLocationRepository locations;
    private final ProjectMembershipRepository memberships;
    private final ActivityRepository activities;
    private final RegistrationRepository registrations;
    private final OutcomeRepository outcomes;
    private final ProjectJson json;
    private final PermissionService permissions;
    private final ProjectAccessService access;
    private final ProjectMemberViewService memberViews;
    private final ProjectCoverStorageService coverStorage;
    private final ProjectContentImageStorageService contentImageStorage;
    private final ProjectImageAssetRepository imageAssets;
    private final ReviewerNotificationService reviewerNotifications;

    public WorkspaceProjectService(
        ProjectRepository projects,
        ProjectLocationRepository locations,
        ProjectMembershipRepository memberships,
        ActivityRepository activities,
        RegistrationRepository registrations,
        OutcomeRepository outcomes,
        ProjectJson json,
        PermissionService permissions,
        ProjectAccessService access,
        ProjectMemberViewService memberViews,
        ProjectCoverStorageService coverStorage,
        ProjectContentImageStorageService contentImageStorage,
        ProjectImageAssetRepository imageAssets,
        ReviewerNotificationService reviewerNotifications
    ) {
        this.projects = projects;
        this.locations = locations;
        this.memberships = memberships;
        this.activities = activities;
        this.registrations = registrations;
        this.outcomes = outcomes;
        this.json = json;
        this.permissions = permissions;
        this.access = access;
        this.memberViews = memberViews;
        this.coverStorage = coverStorage;
        this.contentImageStorage = contentImageStorage;
        this.imageAssets = imageAssets;
        this.reviewerNotifications = reviewerNotifications;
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
        long ongoing = participating.stream()
            .filter(project -> project.getReviewStatus() == ProjectReviewStatus.APPROVED)
            .filter(project -> project.getStage() == ProjectStage.ONGOING)
            .count();
        long pendingApplications = 0;
        long pendingMembershipApplications = 0;
        long pendingOutcomes = 0;
        if (!participating.isEmpty()) {
            List<Long> participantIds = participating.stream().map(Project::getId).toList();
            List<Long> ownedIds = participating.stream()
                .filter(project -> project.getOwnerId().equals(currentUser.id()))
                .map(Project::getId)
                .toList();
            if (!ownedIds.isEmpty()) {
                pendingMembershipApplications = memberships.countByProjectIdInAndRequestTypeAndStatus(
                    ownedIds,
                    ProjectMembershipRequestType.APPLICATION,
                    ProjectMembershipStatus.PENDING
                );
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
            pendingMembershipApplications,
            pendingOutcomes
        );
    }

    @Transactional(readOnly = true)
    public WorkspaceProjectResponse getMine(AuthenticatedUser currentUser, Long id) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_READ_OWN);
        return toResponse(currentUser, access.requireParticipant(id, currentUser.id()));
    }

    @Transactional
    public WorkspaceProjectResponse setScheduleCompletion(
        AuthenticatedUser currentUser, Long id, int index, boolean done
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_UPDATE_OWN);
        Project project = projects.findByIdForUpdate(id).orElseThrow(ProjectAccessService::notFound);
        if (!project.getOwnerId().equals(currentUser.id())) throw ProjectAccessService.notFound();
        access.requireApproved(project);
        List<Object> schedule = new ArrayList<>(json.readObjectList(project.getScheduleJson()));
        if (index < 0 || index >= schedule.size() || !(schedule.get(index) instanceof Map<?, ?> row)) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "SCHEDULE_NOT_FOUND", "行程不存在");
        }
        Map<String, Object> updated = new HashMap<>();
        row.forEach((key, value) -> updated.put(String.valueOf(key), value));
        updated.put("done", done);
        schedule.set(index, updated);
        project.setScheduleJson(json.write(schedule));
        projects.saveAndFlush(project);
        return toResponse(currentUser, project);
    }

    @Transactional
    public WorkspaceProjectResponse submitNew(
        AuthenticatedUser currentUser, ProjectSubmissionRequest request, MultipartFile cover, List<MultipartFile> images
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_CREATE);
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_SUBMIT);
        Project project = new Project();
        project.setOwnerId(currentUser.id());
        project.setReviewStatus(ProjectReviewStatus.SUBMITTED);
        project.setStage(ProjectStage.ONGOING);
        applyRequest(project, request);
        projects.saveAndFlush(project);
        replaceLocations(project, request.locations());
        return finishSubmission(currentUser, project, cover, images);
    }

    @Transactional
    public WorkspaceProjectResponse resubmit(
        AuthenticatedUser currentUser, Long id, ProjectSubmissionRequest request, MultipartFile cover, List<MultipartFile> images
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_UPDATE_OWN);
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_SUBMIT);
        Project project = access.requireOwner(id, currentUser.id());
        requireEditable(project);
        applyRequest(project, request);
        replaceLocations(project, request.locations());
        return finishSubmission(currentUser, project, cover, images);
    }

    private WorkspaceProjectResponse finishSubmission(
        AuthenticatedUser currentUser, Project project, MultipartFile cover, List<MultipartFile> images
    ) {
        requireComplete(project);
        List<MultipartFile> files = images == null ? List.of() : images;
        if (files.size() > 20) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "TOO_MANY_IMAGES", "正文图片最多 20 张");
        }
        String content = project.getContentMarkdown();
        for (int i = 0; i < files.size(); i++) {
            String marker = "/__declaration_image_" + i + "__";
            if (!content.contains(marker)) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "UNREFERENCED_IMAGE", "正文中缺少上传图片的引用");
            }
            MultipartFile image = files.get(i);
            String url = contentImageStorage.store(project.getId(), image);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) contentImageStorage.delete(url);
                }
            });
            ProjectImageAsset asset = new ProjectImageAsset();
            asset.setProjectId(project.getId());
            asset.setUrl(url);
            asset.setLabel(imageLabel(image));
            imageAssets.save(asset);
            content = content.replace(marker, url);
        }
        if (content.contains("/__declaration_image_") || content.contains("data:image/")) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "MISSING_CONTENT_IMAGE", "正文图片未完整上传");
        }
        project.setContentMarkdown(content);
        replaceCoverAfterCommit(project, cover);
        project.setReviewStatus(ProjectReviewStatus.SUBMITTED);
        project.setSubmittedAt(Instant.now());
        project.setReviewedAt(null);
        project.setReviewerId(null);
        project.setReviewNote(null);
        Project saved = projects.save(project);
        // 首次送审与驳回后重报都会走到这里；每次提交时间不同，按提交时间区分待审核提醒。
        reviewerNotifications.notifyReviewers(
            PermissionKeys.PROJECT_REVIEW,
            NotificationType.PROJECT,
            NotificationTemplates.PROJECT_REVIEW_PENDING,
            Map.of("projectName", saved.getName()),
            "project",
            saved.getId(),
            "project-review-pending:" + saved.getId() + ":" + saved.getSubmittedAt().toEpochMilli()
        );
        return toResponse(currentUser, saved);
    }

    private static String imageLabel(MultipartFile image) {
        String name = image == null ? null : image.getOriginalFilename();
        if (name == null || name.isBlank()) return "上传图片";
        name = name.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) name = name.substring(slash + 1);
        name = name.replaceAll("[\\p{Cntrl}]", "").trim();
        if (name.isBlank()) return "上传图片";
        return name.length() <= 255 ? name : name.substring(0, 255);
    }

    private void requireEditable(Project project) {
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
    }

    // 申报材料齐全才允许送审；缺项不向前端罗列细节。
    private void requireComplete(Project project) {
        long locationCount = locations.countByProjectId(project.getId());
        List<Object> schedule = json.readObjectList(project.getScheduleJson());
        boolean incomplete = (project.getCategory() == 9 && isBlank(project.getCategoryName()))
            || isBlank(project.getSummary())
            || locationCount == 0
            || isBlank(project.getContentMarkdown())
            || json.readStringList(project.getOutcomesPlanJson()).stream().allMatch(WorkspaceProjectService::isBlank)
            || schedule.isEmpty()
            || schedule.stream().anyMatch(row -> !hasValidLocations(row, locationCount));
        if (incomplete) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PROJECT_INCOMPLETE", "申报材料不完整");
        }
    }

    // 每条行程必须绑定至少一个已申报地点，下标不得越界。
    private static boolean hasValidLocations(Object row, long locationCount) {
        if (!(row instanceof Map<?, ?> phase)) return false;
        if (!(phase.get("phase") instanceof String name) || name.isBlank()) return false;
        if (!(phase.get("date") instanceof String start) || !(phase.get("endDate") instanceof String end)) return false;
        try {
            if (!start.matches("\\d{4}-\\d{2}-\\d{2}") || !end.matches("\\d{4}-\\d{2}-\\d{2}")) return false;
            if (java.time.LocalDate.parse(end).isBefore(java.time.LocalDate.parse(start))) return false;
        } catch (java.time.format.DateTimeParseException error) {
            return false;
        }
        if (!(phase.get("locations") instanceof List<?> seqs) || seqs.isEmpty()) return false;
        for (Object seq : seqs) {
            if (!(seq instanceof Number number)) return false;
            int value = number.intValue();
            if (number.doubleValue() != value || value < 0 || value >= locationCount) return false;
        }
        return true;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String blankToNull(String value) {
        return isBlank(value) ? null : value;
    }

    private void applyRequest(Project project, ProjectSubmissionRequest request) {
        project.setName(request.name());
        project.setSummary(request.summary());
        project.setCategory(request.category() == null ? 0 : request.category());
        project.setCategoryName(normalizeCategoryName(request.categoryName()));
        project.setContentMarkdown(blankToNull(request.content()));
        project.setSchool(request.school());
        project.setScheduleJson(json.write(request.schedule()));
        project.setOutcomesPlanJson(json.write(request.outcomesPlan()));
    }

    private static String normalizeCategoryName(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    private void replaceCoverAfterCommit(Project project, MultipartFile cover) {
        if (cover == null) return;
        String previous = project.getCover();
        String stored = coverStorage.store(project.getId(), cover);
        project.setCover(stored);

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            coverStorage.delete(previous);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == TransactionSynchronization.STATUS_COMMITTED) {
                    coverStorage.delete(previous);
                } else {
                    coverStorage.delete(stored);
                }
            }
        });
    }

    // 地点整表替换，完整性校验在同一提交事务内完成。
    private void replaceLocations(Project project, List<ProjectSubmissionRequest.LocationInput> inputs) {
        locations.deleteByProjectId(project.getId());
        if (inputs == null) return;
        int seq = 0;
        for (ProjectSubmissionRequest.LocationInput input : inputs) {
            if (input == null || input.centroid() == null || input.centroid().size() < 2) continue;
            Double lng = input.centroid().get(0);
            Double lat = input.centroid().get(1);
            if (lng == null || lat == null) continue;
            ProjectLocation location = new ProjectLocation();
            location.setProjectId(project.getId());
            location.setSeq(seq++);
            location.setProvince(blankToNull(input.province()));
            location.setAdcode(input.adcode());
            location.setCity(blankToNull(input.city()));
            location.setCityAdcode(input.cityAdcode());
            location.setAddress(blankToNull(input.address()));
            location.setLng(lng);
            location.setLat(lat);
            locations.save(location);
        }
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
        Map<Long, Activity> activityById = projectActivities.stream()
            .collect(Collectors.toMap(Activity::getId, activity -> activity));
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
                    Activity activity = activityById.get(registration.getActivityId());
                    if (activity == null) continue;
                    applicationsByProject
                        .computeIfAbsent(activityToProject.get(registration.getActivityId()), key -> new ArrayList<>())
                        .add(ApplicationResponse.from(registration, activity.getTitle()));
                }
            }
        }

        Map<Long, Integer> pendingMembershipApplicationsByProject = new HashMap<>();
        if (!ownedIds.isEmpty()) {
            memberships.findByProjectIdInAndRequestTypeAndStatusOrderByCreatedAtAsc(
                ownedIds,
                ProjectMembershipRequestType.APPLICATION,
                ProjectMembershipStatus.PENDING
            ).forEach(membership -> pendingMembershipApplicationsByProject.merge(
                membership.getProjectId(),
                1,
                Integer::sum
            ));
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

        Map<Long, List<ProjectLocation>> locationsByProject = locations
            .findByProjectIdInOrderByProjectIdAscSeqAsc(projectIds)
            .stream()
            .collect(Collectors.groupingBy(ProjectLocation::getProjectId));

        return projectList.stream()
            .map(project -> WorkspaceProjectResponse.from(
                project,
                ProjectLocationDto.list(locationsByProject.getOrDefault(project.getId(), List.of())),
                project.getOwnerId().equals(currentUser.id()) ? "owner" : "member",
                project.getContentMarkdown() == null ? "" : project.getContentMarkdown(),
                json.readObjectList(project.getScheduleJson()),
                json.readStringList(project.getOutcomesPlanJson()),
                membersByProject.getOrDefault(project.getId(), List.of()),
                pendingMembershipApplicationsByProject.getOrDefault(project.getId(), 0),
                applicationsByProject.getOrDefault(project.getId(), List.of()),
                outcomesByProject.getOrDefault(project.getId(), List.of())
            ))
            .toList();
    }
}
