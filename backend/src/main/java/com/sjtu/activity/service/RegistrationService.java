package com.sjtu.activity.service;

import com.sjtu.activity.domain.Activity;
import com.sjtu.activity.domain.Registration;
import com.sjtu.activity.domain.RegistrationStatus;
import com.sjtu.activity.dto.RegistrationRequest;
import com.sjtu.activity.repository.ActivityRepository;
import com.sjtu.activity.repository.RegistrationRepository;
import com.sjtu.auth.dto.OkResponse;
import com.sjtu.project.domain.ProjectListingStatus;
import com.sjtu.project.domain.ProjectReviewStatus;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.project.service.ProjectAccessService;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 学生报名：锁活动行判断名额，唯一约束兜底并发下的重复报名。
@Service
public class RegistrationService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    private final ActivityRepository activities;
    private final RegistrationRepository registrations;
    private final ProjectRepository projects;
    private final PermissionService permissions;
    private final ProjectAccessService access;

    public RegistrationService(
        ActivityRepository activities,
        RegistrationRepository registrations,
        ProjectRepository projects,
        PermissionService permissions,
        ProjectAccessService access
    ) {
        this.activities = activities;
        this.registrations = registrations;
        this.projects = projects;
        this.permissions = permissions;
        this.access = access;
    }

    @Transactional
    public OkResponse register(AuthenticatedUser currentUser, Long activityId, RegistrationRequest request) {
        permissions.requirePermission(currentUser, PermissionKeys.REGISTRATION_CREATE);
        String name = trimmed(request.name());
        String studentId = trimmed(request.studentId());
        String contact = trimmed(request.contact());
        String note = trimmed(request.note());
        if (name.isEmpty() || studentId.isEmpty() || contact.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_REGISTRATION",
                "\u8bf7\u586b\u5199\u5b8c\u6574\u62a5\u540d\u4fe1\u606f");
        }
        if (name.length() > 80 || studentId.length() > 32 || contact.length() > 80 || note.length() > 500) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_REGISTRATION",
                "\u62a5\u540d\u4fe1\u606f\u8fc7\u957f");
        }

        Activity activity = activities.findByIdForUpdate(activityId)
            .orElseThrow(RegistrationService::activityNotFound);
        // 项目未发布时对外等同活动不存在，避免泄露草稿 / 下架项目。
        projects.findByIdAndReviewStatusAndListingStatus(
                activity.getProjectId(), ProjectReviewStatus.APPROVED, ProjectListingStatus.ONLINE)
            .orElseThrow(RegistrationService::activityNotFound);
        LocalDate registrationCutoff = activity.getEndDate() == null
            ? activity.getStartDate()
            : activity.getEndDate();
        if (LocalDate.now(BUSINESS_ZONE).isAfter(registrationCutoff)) {
            throw new BusinessException(HttpStatus.CONFLICT, "ACTIVITY_ENDED", "活动报名已截止");
        }
        if (!access.isParticipant(activity.getProjectId(), currentUser.id())) {
            throw new BusinessException(
                HttpStatus.FORBIDDEN,
                "PROJECT_MEMBERS_ONLY",
                "仅项目成员可以报名活动"
            );
        }

        Optional<Registration> existing = registrations.findByActivityIdAndUserId(activityId, currentUser.id());
        if (existing.filter(registration -> registration.getStatus() == RegistrationStatus.PENDING
            || registration.getStatus() == RegistrationStatus.APPROVED).isPresent()) {
            throw alreadyRegistered();
        }
        if (activity.getCapacity() > 0
            && registrations.countByActivityIdAndStatusIn(activityId, ActivityCatalogService.OCCUPYING)
                >= activity.getCapacity()) {
            throw new BusinessException(HttpStatus.CONFLICT, "ACTIVITY_FULL",
                "\u8be5\u6d3b\u52a8\u540d\u989d\u5df2\u6ee1");
        }

        Registration registration = existing.orElseGet(Registration::new);
        registration.setActivityId(activityId);
        registration.setUserId(currentUser.id());
        registration.setName(name);
        registration.setStudentId(studentId);
        registration.setContact(contact);
        registration.setNote(note.isEmpty() ? null : note);
        registration.setStatus(RegistrationStatus.PENDING);
        registration.setDecidedAt(null);
        registration.setDecidedBy(null);
        try {
            registrations.saveAndFlush(registration);
        } catch (DataIntegrityViolationException e) {
            throw alreadyRegistered();
        }
        return OkResponse.success();
    }

    private static String trimmed(String value) {
        return value == null ? "" : value.trim();
    }

    private static BusinessException activityNotFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "ACTIVITY_NOT_FOUND",
            "\u6d3b\u52a8\u4e0d\u5b58\u5728");
    }

    private static BusinessException alreadyRegistered() {
        return new BusinessException(HttpStatus.CONFLICT, "ALREADY_REGISTERED",
            "\u4f60\u5df2\u62a5\u540d\u8be5\u6d3b\u52a8\uff0c\u8bf7\u52ff\u91cd\u590d\u63d0\u4ea4");
    }
}
