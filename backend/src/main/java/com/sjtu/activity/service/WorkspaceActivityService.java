package com.sjtu.activity.service;

import com.sjtu.activity.domain.Activity;
import com.sjtu.activity.domain.LocationSeqs;
import com.sjtu.activity.domain.Registration;
import com.sjtu.activity.domain.RegistrationStatus;
import com.sjtu.activity.dto.ActivityResponse;
import com.sjtu.activity.dto.ActivitySaveRequest;
import com.sjtu.activity.dto.ApplicationDecisionRequest;
import com.sjtu.activity.dto.ApplicationResponse;
import com.sjtu.activity.repository.ActivityRepository;
import com.sjtu.activity.repository.RegistrationRepository;
import com.sjtu.notification.domain.NotificationType;
import com.sjtu.notification.service.NotificationService;
import com.sjtu.notification.service.NotificationTemplates;
import com.sjtu.project.domain.Project;
import com.sjtu.project.repository.ProjectLocationRepository;
import com.sjtu.project.service.ProjectAccessService;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 负责人管理本人项目下的活动与报名审批。
@Service
public class WorkspaceActivityService {

    private final ActivityRepository activities;
    private final RegistrationRepository registrations;
    private final ProjectLocationRepository locations;
    private final PermissionService permissions;
    private final ActivityCatalogService catalog;
    private final ProjectAccessService access;
    private final NotificationService notifications;

    public WorkspaceActivityService(
        ActivityRepository activities,
        RegistrationRepository registrations,
        ProjectLocationRepository locations,
        PermissionService permissions,
        ActivityCatalogService catalog,
        ProjectAccessService access,
        NotificationService notifications
    ) {
        this.activities = activities;
        this.registrations = registrations;
        this.locations = locations;
        this.permissions = permissions;
        this.catalog = catalog;
        this.access = access;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> list(AuthenticatedUser currentUser, Long projectId) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_READ_OWN);
        access.requireParticipant(projectId, currentUser.id());
        return catalog.toResponses(
            activities.findByProjectIdAndArchivedAtIsNullOrderByStartDateAsc(projectId),
            currentUser.id()
        );
    }

    @Transactional
    public ActivityResponse create(AuthenticatedUser currentUser, Long projectId, ActivitySaveRequest request) {
        permissions.requirePermission(currentUser, PermissionKeys.ACTIVITY_MANAGE_OWN);
        Project project = loadOwnedProject(currentUser, projectId);
        Activity activity = new Activity();
        activity.setProjectId(projectId);
        apply(activity, request, projectId);
        ActivityResponse response = ActivityResponse.from(activities.save(activity), 0);
        // 公开目录的"可报名"标志由活动存量事实驱动。
        project.setHasRegistration(true);
        return response;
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
        Activity activity = loadActivityForUpdate(projectId, activityId);
        apply(activity, request, projectId);
        long enrolled = registrations.countByActivityIdAndStatusIn(
            activity.getId(),
            ActivityCatalogService.OCCUPYING
        );
        if (activity.getCapacity() > 0 && activity.getCapacity() < enrolled) {
            throw new BusinessException(
                HttpStatus.CONFLICT,
                "CAPACITY_BELOW_ENROLLED",
                "名额不能少于当前待审核和已通过人数"
            );
        }
        Activity saved = activities.save(activity);
        return ActivityResponse.from(saved, enrolled);
    }

    @Transactional
    public void delete(AuthenticatedUser currentUser, Long projectId, Long activityId) {
        permissions.requirePermission(currentUser, PermissionKeys.ACTIVITY_MANAGE_OWN);
        Project project = loadOwnedProject(currentUser, projectId);
        Activity activity = loadActivityForUpdate(projectId, activityId);
        if (registrations.existsByActivityIdAndStatusIn(
            activity.getId(),
            ActivityCatalogService.OCCUPYING
        )) {
            throw new BusinessException(
                HttpStatus.CONFLICT,
                "ACTIVITY_HAS_ACTIVE_REGISTRATIONS",
                "活动存在待审核或已通过的报名，不能删除"
            );
        }
        // 有历史报名时只从活动目录隐藏，保留报名记录供后续追溯。
        if (registrations.existsByActivityId(activity.getId())) {
            activity.setArchivedAt(Instant.now());
            activities.save(activity);
        } else {
            activities.delete(activity);
        }
        project.setHasRegistration(activities.existsByProjectIdAndArchivedAtIsNull(projectId));
    }

    @Transactional
    public ApplicationResponse decideApplication(
        AuthenticatedUser currentUser,
        Long projectId,
        Long applicationId,
        ApplicationDecisionRequest request
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.ACTIVITY_MANAGE_OWN);
        Project project = loadOwnedProject(currentUser, projectId);
        String decision = request.status() == null ? "" : request.status().trim().toLowerCase();
        boolean approved = "approved".equals(decision);
        if (!approved && !"rejected".equals(decision)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_DECISION",
                "无效的审批结果");
        }
        List<Long> activityIds = activities.findByProjectIdAndArchivedAtIsNullOrderByStartDateAsc(projectId)
            .stream()
            .map(Activity::getId)
            .toList();
        Registration registration = activityIds.isEmpty()
            ? null
            : registrations.findByIdAndActivityIdInForUpdate(applicationId, activityIds).orElse(null);
        if (registration == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND",
                "报名申请不存在");
        }
        if (registration.getStatus() != RegistrationStatus.PENDING) {
            throw new BusinessException(HttpStatus.CONFLICT, "APPLICATION_NOT_PENDING",
                "该申请已处理");
        }
        registration.setStatus(approved ? RegistrationStatus.APPROVED : RegistrationStatus.REJECTED);
        registration.setDecidedAt(Instant.now());
        registration.setDecidedBy(currentUser.id());
        Registration saved = registrations.save(registration);
        Activity savedActivity = activities.findById(saved.getActivityId()).orElseThrow();
        String activityTitle = savedActivity.getTitle();
        notifications.create(
            saved.getUserId(),
            NotificationType.REGISTRATION,
            approved ? NotificationTemplates.REGISTRATION_APPROVED : NotificationTemplates.REGISTRATION_REJECTED,
            Map.of("activityTitle", activityTitle, "projectName", project.getName()),
            "project",
            projectId,
            "registration-decision:" + saved.getId() + ":" + saved.getDecidedAt()
        );
        return ApplicationResponse.from(saved, activityTitle);
    }

    private Project loadOwnedProject(AuthenticatedUser currentUser, Long projectId) {
        Project project = access.requireOwner(projectId, currentUser.id());
        access.requireApproved(project);
        return project;
    }

    private Activity loadActivityForUpdate(Long projectId, Long activityId) {
        return activities.findByIdAndProjectIdForUpdate(activityId, projectId)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "ACTIVITY_NOT_FOUND",
                "活动不存在"));
    }

    private void apply(Activity activity, ActivitySaveRequest request, Long projectId) {
        String title = request.title().trim();
        String place = request.place().trim();
        String description = request.description() == null ? "" : request.description().trim();
        if (title.length() > 120 || place.length() > 200 || description.length() > 2000) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_ACTIVITY",
                "活动信息过长");
        }
        LocalDate start = parseDate(request.date());
        LocalDate end = request.endDate() == null || request.endDate().isBlank()
            ? null
            : parseDate(request.endDate());
        if (end != null && end.isBefore(start)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_DATE",
                "结束日期不能早于开始日期");
        }
        int capacity = request.capacity() == null ? 0 : request.capacity();
        if (capacity < 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_CAPACITY",
                "名额不能为负数");
        }
        activity.setTitle(title);
        activity.setStartDate(start);
        activity.setEndDate(end);
        activity.setPlace(place);
        activity.setCapacity(capacity);
        activity.setDescription(description.isEmpty() ? null : description);
        activity.setLocationSeqs(LocationSeqs.join(validatedSeqs(request.locationSeqs(), projectId)));
    }

    // 活动必须绑定至少一个项目地点；下标去重且不得越界。
    private List<Integer> validatedSeqs(List<Integer> seqs, Long projectId) {
        List<Integer> distinct = seqs == null
            ? List.of()
            : seqs.stream().filter(Objects::nonNull).distinct().toList();
        if (distinct.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "LOCATION_REQUIRED",
                "请选择活动关联的项目地点");
        }
        long count = locations.countByProjectId(projectId);
        for (Integer seq : distinct) {
            if (seq < 0 || seq >= count) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_LOCATION",
                    "关联地点不存在");
            }
        }
        return distinct;
    }

    private static LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_DATE",
                "日期格式不合法");
        }
    }
}
