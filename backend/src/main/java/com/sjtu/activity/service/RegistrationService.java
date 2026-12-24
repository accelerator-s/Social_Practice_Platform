package com.sjtu.activity.service;

import com.sjtu.activity.domain.Activity;
import com.sjtu.activity.domain.ActivityPolicy;
import com.sjtu.activity.domain.Registration;
import com.sjtu.activity.domain.RegistrationStatus;
import com.sjtu.activity.dto.RegistrationRequest;
import com.sjtu.activity.repository.ActivityRepository;
import com.sjtu.activity.repository.RegistrationRepository;
import com.sjtu.auth.dto.OkResponse;
import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectListingStatus;
import com.sjtu.project.domain.ProjectReviewStatus;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.project.service.ProjectAccessService;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import java.time.LocalDate;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 报名时锁定活动行检查名额，唯一约束防止并发重复报名。
@Service
public class RegistrationService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    private final ActivityRepository activities;
    private final RegistrationRepository registrations;
    private final ProjectRepository projects;
    private final PermissionService permissions;
    private final ProjectAccessService access;
    private final ActivityPolicyService policies;

    public RegistrationService(
        ActivityRepository activities,
        RegistrationRepository registrations,
        ProjectRepository projects,
        PermissionService permissions,
        ProjectAccessService access,
        ActivityPolicyService policies
    ) {
        this.activities = activities;
        this.registrations = registrations;
        this.projects = projects;
        this.permissions = permissions;
        this.access = access;
        this.policies = policies;
    }

    @Transactional
    public OkResponse register(AuthenticatedUser currentUser, Long activityId, RegistrationRequest request) {
        permissions.requirePermission(currentUser, PermissionKeys.REGISTRATION_CREATE);
        String name = trimmed(currentUser.user().getName());
        String studentId = trimmed(currentUser.user().getStudentId());
        String contact = trimmed(currentUser.user().getPhone());
        if (contact.isEmpty()) contact = trimmed(currentUser.user().getEmail());
        String note = trimmed(request.note());
        if (name.isEmpty() || studentId.isEmpty() || contact.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PROFILE_INCOMPLETE",
                "请先在账号资料中补全姓名、学号和联系方式");
        }
        if (name.length() > 80 || studentId.length() > 32 || contact.length() > 80 || note.length() > 500) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_REGISTRATION",
                "报名信息过长");
        }

        Activity initial = activities.findById(activityId).orElseThrow(RegistrationService::activityNotFound);
        policies.lockProject(initial.getProjectId());
        Activity activity = activities.findByIdForUpdate(activityId)
            .orElseThrow(RegistrationService::activityNotFound);
        // 项目未发布时对外等同活动不存在，避免泄露未审核或下架项目。
        Project project = projects.findByIdAndReviewStatusAndListingStatus(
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

        ActivityPolicy policy = ActivityPolicy.of(activity);
        if (policy.required()) throw ActivityPolicyService.fail("REQUIRED_ACTIVITY", "必选活动由系统自动报名，请联系负责人");
        if (policy.choice()) throw ActivityPolicyService.fail("CHOICE_GROUP_REQUIRED", "请按选修组一次提交选定的活动");
        policies.checkWindow(activity, false);
        policies.checkConflict(activity, currentUser.id());

        Optional<Registration> existing = registrations.findByActivityIdAndUserIdForUpdate(
            activityId,
            currentUser.id()
        );
        if (existing.filter(registration -> registration.getStatus() == RegistrationStatus.PENDING
            || registration.getStatus() == RegistrationStatus.APPROVED).isPresent()) {
            throw alreadyRegistered();
        }
        if (activity.getCapacity() > 0
            && registrations.countByActivityIdAndStatusIn(activityId, ActivityCatalogService.OCCUPYING)
                >= activity.getCapacity()) {
            throw new BusinessException(HttpStatus.CONFLICT, "ACTIVITY_FULL",
                "该活动名额已满");
        }

        Registration registration = existing.orElseGet(Registration::new);
        registration.setActivityId(activityId);
        registration.setUserId(currentUser.id());
        registration.setName(name);
        registration.setStudentId(studentId);
        registration.setContact(contact);
        registration.setNote(note.isEmpty() ? null : note);
        registration.setStatus(policy.reviewRequired() ? RegistrationStatus.PENDING : RegistrationStatus.APPROVED);
        registration.setDecidedAt(policy.reviewRequired() ? null : Instant.now());
        registration.setDecidedBy(null);
        try {
            registrations.saveAndFlush(registration);
        } catch (DataIntegrityViolationException e) {
            throw alreadyRegistered();
        }
        if (registration.getStatus() == RegistrationStatus.PENDING) {
            policies.notifyPendingRegistration(project, activity, currentUser.user());
        }
        return OkResponse.success();
    }

    @Transactional
    public OkResponse cancel(AuthenticatedUser currentUser, Long activityId) {
        permissions.requirePermission(currentUser, PermissionKeys.REGISTRATION_CANCEL_SELF);
        Activity initial = activities.findById(activityId).orElseThrow(RegistrationService::activityNotFound);
        policies.lockProject(initial.getProjectId());
        Activity activity = activities.findByIdForUpdate(activityId).orElseThrow(RegistrationService::activityNotFound);
        Registration registration = registrations.findByActivityIdAndUserIdForUpdate(
                activityId,
                currentUser.id()
            )
            .orElseThrow(() -> new BusinessException(
                HttpStatus.NOT_FOUND,
                "REGISTRATION_NOT_FOUND",
                "未找到你的活动报名记录"
            ));
        if (registration.getStatus() != RegistrationStatus.PENDING
            && registration.getStatus() != RegistrationStatus.APPROVED) {
            throw new BusinessException(
                HttpStatus.CONFLICT,
                "REGISTRATION_NOT_ACTIVE",
                "该活动报名已不在参与状态"
            );
        }
        LocalDate effectiveEnd = activity.getEndDate() == null
            ? activity.getStartDate()
            : activity.getEndDate();
        if (LocalDate.now(BUSINESS_ZONE).isAfter(effectiveEnd)) {
            throw new BusinessException(
                HttpStatus.CONFLICT,
                "ACTIVITY_ENDED",
                "活动已结束，不能退出"
            );
        }

        policies.checkWindow(activity, true);
        if (ActivityPolicy.of(activity).choice()) throw ActivityPolicyService.fail("CHOICE_GROUP_REQUIRED", "选修活动请整组更换，不能单独减少参加项数");
        registration.setStatus(RegistrationStatus.CANCELLED);
        registration.setDecidedAt(Instant.now());
        registration.setDecidedBy(currentUser.id());
        registrations.save(registration);
        return OkResponse.success();
    }

    private static String trimmed(String value) {
        return value == null ? "" : value.trim();
    }

    private static BusinessException activityNotFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "ACTIVITY_NOT_FOUND",
            "活动不存在");
    }

    private static BusinessException alreadyRegistered() {
        return new BusinessException(HttpStatus.CONFLICT, "ALREADY_REGISTERED",
            "你已报名该活动，请勿重复提交");
    }
}
