package com.sjtu.activity.service;

import com.sjtu.activity.domain.Activity;
import com.sjtu.activity.domain.Registration;
import com.sjtu.activity.domain.RegistrationStatus;
import com.sjtu.activity.dto.ActivityResponse;
import com.sjtu.activity.dto.ActivitySaveRequest;
import com.sjtu.activity.dto.ApplicationDecisionRequest;
import com.sjtu.activity.dto.ApplicationResponse;
import com.sjtu.activity.repository.ActivityRepository;
import com.sjtu.activity.repository.RegistrationRepository;
import com.sjtu.project.domain.Project;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 负责人管理本人项目下的活动与报名审批。
@Service
public class WorkspaceActivityService {

    private final ActivityRepository activities;
    private final RegistrationRepository registrations;
    private final ProjectRepository projects;
    private final PermissionService permissions;
    private final ActivityCatalogService catalog;

    public WorkspaceActivityService(
        ActivityRepository activities,
        RegistrationRepository registrations,
        ProjectRepository projects,
        PermissionService permissions,
        ActivityCatalogService catalog
    ) {
        this.activities = activities;
        this.registrations = registrations;
        this.projects = projects;
        this.permissions = permissions;
        this.catalog = catalog;
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> list(AuthenticatedUser currentUser, Long projectId) {
        permissions.requirePermission(currentUser, PermissionKeys.ACTIVITY_MANAGE_OWN);
        loadOwnedProject(currentUser, projectId);
        return catalog.toResponses(activities.findByProjectIdOrderByStartDateAsc(projectId));
    }

    @Transactional
    public ActivityResponse create(AuthenticatedUser currentUser, Long projectId, ActivitySaveRequest request) {
        permissions.requirePermission(currentUser, PermissionKeys.ACTIVITY_MANAGE_OWN);
        loadOwnedProject(currentUser, projectId);
        Activity activity = new Activity();
        activity.setProjectId(projectId);
        apply(activity, request);
        return ActivityResponse.from(activities.save(activity), 0);
    }

    @Transactional
    public ActivityResponse update(
        AuthenticatedUser currentUser,
        Long projectId,
        Long activityId,
        ActivitySaveRequest request
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.ACTIVITY_MANAGE_OWN);
        loadOwnedProject(currentUser, projectId);
        Activity activity = loadActivity(projectId, activityId);
        apply(activity, request);
        Activity saved = activities.save(activity);
        long enrolled = registrations.countByActivityIdAndStatusIn(saved.getId(), ActivityCatalogService.OCCUPYING);
        return ActivityResponse.from(saved, enrolled);
    }

    @Transactional
    public void delete(AuthenticatedUser currentUser, Long projectId, Long activityId) {
        permissions.requirePermission(currentUser, PermissionKeys.ACTIVITY_MANAGE_OWN);
        loadOwnedProject(currentUser, projectId);
        Activity activity = loadActivity(projectId, activityId);
        // 已有报名记录时删除会连带丢申请数据，先拒绝。
        if (registrations.existsByActivityId(activity.getId())) {
            throw new BusinessException(HttpStatus.CONFLICT, "ACTIVITY_HAS_REGISTRATIONS",
                "\u8be5\u6d3b\u52a8\u5df2\u6709\u62a5\u540d\u8bb0\u5f55\uff0c\u4e0d\u53ef\u5220\u9664");
        }
        activities.delete(activity);
    }

    @Transactional
    public ApplicationResponse decideApplication(
        AuthenticatedUser currentUser,
        Long projectId,
        Long applicationId,
        ApplicationDecisionRequest request
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.ACTIVITY_MANAGE_OWN);
        loadOwnedProject(currentUser, projectId);
        String decision = request.status() == null ? "" : request.status().trim().toLowerCase();
        boolean approved = "approved".equals(decision);
        if (!approved && !"rejected".equals(decision)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_DECISION",
                "\u65e0\u6548\u7684\u5ba1\u6279\u7ed3\u679c");
        }
        List<Long> activityIds = activities.findByProjectIdOrderByStartDateAsc(projectId)
            .stream()
            .map(Activity::getId)
            .toList();
        Registration registration = activityIds.isEmpty()
            ? null
            : registrations.findByIdAndActivityIdIn(applicationId, activityIds).orElse(null);
        if (registration == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND",
                "\u62a5\u540d\u7533\u8bf7\u4e0d\u5b58\u5728");
        }
        if (registration.getStatus() != RegistrationStatus.PENDING) {
            throw new BusinessException(HttpStatus.CONFLICT, "APPLICATION_NOT_PENDING",
                "\u8be5\u7533\u8bf7\u5df2\u5904\u7406");
        }
        registration.setStatus(approved ? RegistrationStatus.APPROVED : RegistrationStatus.REJECTED);
        registration.setDecidedAt(Instant.now());
        registration.setDecidedBy(currentUser.id());
        return ApplicationResponse.from(registrations.save(registration));
    }

    private Project loadOwnedProject(AuthenticatedUser currentUser, Long projectId) {
        return projects.findByIdAndOwnerId(projectId, currentUser.id())
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PROJECT_NOT_FOUND",
                "\u9879\u76ee\u4e0d\u5b58\u5728"));
    }

    private Activity loadActivity(Long projectId, Long activityId) {
        return activities.findByIdAndProjectId(activityId, projectId)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "ACTIVITY_NOT_FOUND",
                "\u6d3b\u52a8\u4e0d\u5b58\u5728"));
    }

    private void apply(Activity activity, ActivitySaveRequest request) {
        String title = request.title().trim();
        String place = request.place().trim();
        String description = request.description() == null ? "" : request.description().trim();
        if (title.length() > 120 || place.length() > 200 || description.length() > 2000) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_ACTIVITY",
                "\u6d3b\u52a8\u4fe1\u606f\u8fc7\u957f");
        }
        LocalDate start = parseDate(request.date());
        LocalDate end = request.endDate() == null || request.endDate().isBlank()
            ? null
            : parseDate(request.endDate());
        if (end != null && end.isBefore(start)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_DATE",
                "\u7ed3\u675f\u65e5\u671f\u4e0d\u80fd\u65e9\u4e8e\u5f00\u59cb\u65e5\u671f");
        }
        int capacity = request.capacity() == null ? 0 : request.capacity();
        if (capacity < 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_CAPACITY",
                "\u540d\u989d\u4e0d\u80fd\u4e3a\u8d1f\u6570");
        }
        activity.setTitle(title);
        activity.setStartDate(start);
        activity.setEndDate(end);
        activity.setPlace(place);
        activity.setCapacity(capacity);
        activity.setDescription(description.isEmpty() ? null : description);
    }

    private static LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_DATE",
                "\u65e5\u671f\u683c\u5f0f\u4e0d\u5408\u6cd5");
        }
    }
}
