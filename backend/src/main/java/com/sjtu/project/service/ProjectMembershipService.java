package com.sjtu.project.service;

import com.sjtu.activity.domain.Activity;
import com.sjtu.activity.domain.Registration;
import com.sjtu.activity.domain.RegistrationStatus;
import com.sjtu.activity.repository.ActivityRepository;
import com.sjtu.activity.repository.RegistrationRepository;
import com.sjtu.auth.dto.OkResponse;
import com.sjtu.notification.domain.NotificationType;
import com.sjtu.notification.service.NotificationService;
import com.sjtu.notification.service.NotificationTemplates;
import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectListingStatus;
import com.sjtu.project.domain.ProjectMembership;
import com.sjtu.project.domain.ProjectMembershipRequestType;
import com.sjtu.project.domain.ProjectMembershipStatus;
import com.sjtu.project.dto.MemberInvitationRequest;
import com.sjtu.project.dto.MemberLimitRequest;
import com.sjtu.project.dto.CurrentProjectMembershipResponse;
import com.sjtu.project.dto.MembershipApplicationRequest;
import com.sjtu.project.dto.MembershipDecisionRequest;
import com.sjtu.project.dto.ProjectMembershipResponse;
import com.sjtu.project.dto.RecruitmentSettingsRequest;
import com.sjtu.project.repository.ProjectMembershipRepository;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.support.email.SjtuEmail;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.user.domain.User;
import com.sjtu.user.domain.UserStatus;
import com.sjtu.user.repository.UserRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectMembershipService {

    private final ProjectRepository projects;
    private final ProjectMembershipRepository memberships;
    private final UserRepository users;
    private final ActivityRepository activities;
    private final RegistrationRepository registrations;
    private final ProjectAccessService access;
    private final NotificationService notifications;
    private final com.sjtu.activity.service.ActivityPolicyService activityPolicies;

    public ProjectMembershipService(
        ProjectRepository projects,
        ProjectMembershipRepository memberships,
        UserRepository users,
        ActivityRepository activities,
        RegistrationRepository registrations,
        ProjectAccessService access,
        NotificationService notifications,
        com.sjtu.activity.service.ActivityPolicyService activityPolicies
    ) {
        this.projects = projects;
        this.memberships = memberships;
        this.users = users;
        this.activities = activities;
        this.registrations = registrations;
        this.access = access;
        this.notifications = notifications;
        this.activityPolicies = activityPolicies;
    }

    @Transactional
    public OkResponse setRecruitment(
        AuthenticatedUser currentUser,
        Long projectId,
        RecruitmentSettingsRequest request
    ) {
        Project project = lockOwnedApproved(projectId, currentUser.id());
        if (request.enabled()) ensureCapacity(project);
        project.setMemberRecruitmentEnabled(request.enabled());
        return OkResponse.success();
    }

    @Transactional
    public OkResponse setMemberLimit(
        AuthenticatedUser currentUser,
        Long projectId,
        MemberLimitRequest request
    ) {
        Project project = lockOwnedApproved(projectId, currentUser.id());
        int memberLimit = request.memberLimit();
        long activeMembers = activeCount(projectId);
        if (activeMembers > memberLimit) {
            throw new BusinessException(
                HttpStatus.CONFLICT,
                "MEMBER_LIMIT_BELOW_ACTIVE",
                "成员名额不能低于当前有效成员数"
            );
        }

        project.setMemberLimit(memberLimit);
        if (activeMembers >= memberLimit) {
            Instant now = Instant.now();
            project.setMemberRecruitmentEnabled(false);
            memberships.closePendingForFullProject(projectId, currentUser.id(), now);
        }
        return OkResponse.success();
    }

    @Transactional
    public ProjectMembershipResponse invite(
        AuthenticatedUser currentUser,
        Long projectId,
        MemberInvitationRequest request
    ) {
        Project project = lockOwnedApproved(projectId, currentUser.id());
        ensureCapacity(project);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        SjtuEmail.require(email);
        User target = users.findByEmailIgnoreCase(email).filter(this::eligible)
            .orElseThrow(ProjectMembershipService::memberNotEligible);
        if (project.getOwnerId().equals(target.getId())) {
            throw new BusinessException(HttpStatus.CONFLICT, "OWNER_ALREADY_PARTICIPATES", "负责人已经在项目中");
        }
        ProjectMembership membership = preparePending(
            project,
            target,
            currentUser.id(),
            ProjectMembershipRequestType.INVITATION,
            null
        );
        ProjectMembership saved = memberships.save(membership);
        notifications.create(
            target.getId(),
            NotificationType.MEMBERSHIP,
            NotificationTemplates.MEMBERSHIP_INVITED,
            Map.of("projectName", project.getName()),
            "project",
            project.getId(),
            membershipEventKey("invited", saved)
        );
        return response(saved, project, target);
    }

    @Transactional
    public ProjectMembershipResponse apply(
        AuthenticatedUser currentUser,
        Long projectId,
        MembershipApplicationRequest request
    ) {
        Project project = projects.findByIdForUpdate(projectId).orElseThrow(ProjectAccessService::notFound);
        access.requireApproved(project);
        if (project.getListingStatus() != ProjectListingStatus.ONLINE || !project.isMemberRecruitmentEnabled()) {
            throw new BusinessException(HttpStatus.CONFLICT, "PROJECT_NOT_RECRUITING", "项目暂未开放成员报名");
        }
        if (project.getOwnerId().equals(currentUser.id())) {
            throw new BusinessException(HttpStatus.CONFLICT, "OWNER_ALREADY_PARTICIPATES", "负责人已经在项目中");
        }
        ensureCapacity(project);
        User applicant = users.findById(currentUser.id()).filter(this::eligible)
            .orElseThrow(ProjectMembershipService::memberNotEligible);
        ProjectMembership membership = preparePending(
            project,
            applicant,
            currentUser.id(),
            ProjectMembershipRequestType.APPLICATION,
            normalizeNote(request.note())
        );
        ProjectMembership saved = memberships.save(membership);
        notifications.create(
            project.getOwnerId(),
            NotificationType.MEMBERSHIP,
            NotificationTemplates.MEMBERSHIP_APPLICATION_RECEIVED,
            Map.of("projectName", project.getName(), "userName", applicant.getName()),
            "project",
            project.getId(),
            membershipEventKey("application-received", saved)
        );
        return response(saved, project, applicant);
    }

    @Transactional(readOnly = true)
    public CurrentProjectMembershipResponse current(
        AuthenticatedUser currentUser,
        Long projectId
    ) {
        Project project = projects.findById(projectId).orElseThrow(ProjectAccessService::notFound);
        access.requireApproved(project);
        if (project.getListingStatus() != ProjectListingStatus.ONLINE) {
            throw ProjectAccessService.notFound();
        }
        if (project.getOwnerId().equals(currentUser.id())) {
            return new CurrentProjectMembershipResponse("owner", null, false);
        }

        ProjectMembership membership = memberships.findByProjectIdAndUserId(projectId, currentUser.id())
            .orElse(null);
        if (membership == null) {
            return new CurrentProjectMembershipResponse(
                "none",
                null,
                canApply(project, null)
            );
        }
        return new CurrentProjectMembershipResponse(
            membership.getStatus().apiValue(),
            membership.getRequestType().apiValue(),
            canApply(project, membership)
        );
    }

    @Transactional(readOnly = true)
    public List<ProjectMembershipResponse> invitations(AuthenticatedUser currentUser) {
        return responses(memberships.findByUserIdAndRequestTypeAndStatusOrderByCreatedAtDesc(
            currentUser.id(),
            ProjectMembershipRequestType.INVITATION,
            ProjectMembershipStatus.PENDING
        ));
    }

    @Transactional
    public ProjectMembershipResponse acceptInvitation(AuthenticatedUser currentUser, Long membershipId) {
        ProjectMembership snapshot = memberships.findById(membershipId)
            .orElseThrow(ProjectMembershipService::membershipNotFound);
        Project project = projects.findByIdForUpdate(snapshot.getProjectId())
            .orElseThrow(ProjectAccessService::notFound);
        ProjectMembership membership = memberships.findByIdForUpdate(membershipId)
            .orElseThrow(ProjectMembershipService::membershipNotFound);
        requirePendingForUser(membership, currentUser.id(), ProjectMembershipRequestType.INVITATION);
        access.requireApproved(project);
        activate(membership, project, currentUser.id());
        User member = user(membership.getUserId());
        notifications.create(
            project.getOwnerId(),
            NotificationType.MEMBERSHIP,
            NotificationTemplates.MEMBERSHIP_INVITATION_ACCEPTED,
            Map.of("projectName", project.getName(), "userName", member.getName()),
            "project",
            project.getId(),
            membershipEventKey("invitation-accepted", membership)
        );
        return response(membership, project, member);
    }

    @Transactional
    public ProjectMembershipResponse declineInvitation(AuthenticatedUser currentUser, Long membershipId) {
        ProjectMembership membership = memberships.findByIdForUpdate(membershipId)
            .orElseThrow(ProjectMembershipService::membershipNotFound);
        requirePendingForUser(membership, currentUser.id(), ProjectMembershipRequestType.INVITATION);
        end(membership, ProjectMembershipStatus.DECLINED, currentUser.id());
        Project project = projects.findById(membership.getProjectId()).orElseThrow(ProjectAccessService::notFound);
        User member = user(membership.getUserId());
        notifications.create(
            project.getOwnerId(),
            NotificationType.MEMBERSHIP,
            NotificationTemplates.MEMBERSHIP_INVITATION_DECLINED,
            Map.of("projectName", project.getName(), "userName", member.getName()),
            "project",
            project.getId(),
            membershipEventKey("invitation-declined", membership)
        );
        return response(membership, project, member);
    }

    @Transactional(readOnly = true)
    public List<ProjectMembershipResponse> applications(AuthenticatedUser currentUser, Long projectId) {
        Project project = access.requireOwner(projectId, currentUser.id());
        List<ProjectMembership> rows = memberships.findByProjectIdAndRequestTypeAndStatusOrderByCreatedAtAsc(
            projectId,
            ProjectMembershipRequestType.APPLICATION,
            ProjectMembershipStatus.PENDING
        );
        return responses(rows, Map.of(projectId, project));
    }

    @Transactional(readOnly = true)
    public List<ProjectMembershipResponse> invitations(AuthenticatedUser currentUser, Long projectId) {
        Project project = access.requireOwner(projectId, currentUser.id());
        List<ProjectMembership> rows = memberships.findByProjectIdAndRequestTypeAndStatusOrderByCreatedAtAsc(
            projectId,
            ProjectMembershipRequestType.INVITATION,
            ProjectMembershipStatus.PENDING
        );
        return responses(rows, Map.of(projectId, project));
    }

    // 撤回只结束邀请本身，被邀请人的待处理列表随之消失，不再额外发通知。
    @Transactional
    public OkResponse withdrawInvitation(AuthenticatedUser currentUser, Long projectId, Long membershipId) {
        lockOwnedApproved(projectId, currentUser.id());
        ProjectMembership membership = memberships.findByIdForUpdate(membershipId)
            .filter(row -> row.getProjectId().equals(projectId))
            .orElseThrow(ProjectMembershipService::membershipNotFound);
        requirePending(membership, ProjectMembershipRequestType.INVITATION);
        end(membership, ProjectMembershipStatus.CLOSED, currentUser.id());
        return OkResponse.success();
    }

    @Transactional
    public ProjectMembershipResponse decideApplication(
        AuthenticatedUser currentUser,
        Long projectId,
        Long membershipId,
        MembershipDecisionRequest request
    ) {
        Project project = lockOwnedApproved(projectId, currentUser.id());
        ProjectMembership membership = memberships.findByIdForUpdate(membershipId)
            .filter(row -> row.getProjectId().equals(projectId))
            .orElseThrow(ProjectMembershipService::membershipNotFound);
        requirePending(membership, ProjectMembershipRequestType.APPLICATION);
        if ("approved".equalsIgnoreCase(request.status())) {
            activate(membership, project, currentUser.id());
        } else {
            end(membership, ProjectMembershipStatus.REJECTED, currentUser.id());
        }
        User member = user(membership.getUserId());
        notifications.create(
            member.getId(),
            NotificationType.MEMBERSHIP,
            "approved".equalsIgnoreCase(request.status())
                ? NotificationTemplates.MEMBERSHIP_APPLICATION_APPROVED
                : NotificationTemplates.MEMBERSHIP_APPLICATION_REJECTED,
            Map.of("projectName", project.getName()),
            "project",
            project.getId(),
            membershipEventKey("application-" + membership.getStatus().apiValue(), membership)
        );
        return response(membership, project, member);
    }

    @Transactional
    public ProjectMembershipResponse requestLeave(AuthenticatedUser currentUser, Long projectId) {
        Project project = access.requireParticipant(projectId, currentUser.id());
        if (project.getOwnerId().equals(currentUser.id())) {
            throw new BusinessException(HttpStatus.CONFLICT, "OWNER_CANNOT_LEAVE", "项目负责人不能退出项目");
        }
        ProjectMembership membership = memberships.findByProjectIdAndUserId(projectId, currentUser.id())
            .orElseThrow(ProjectMembershipService::membershipNotFound);
        if (membership.getStatus() == ProjectMembershipStatus.LEAVE_REQUESTED) {
            return response(membership, project, user(currentUser.id()));
        }
        if (membership.getStatus() != ProjectMembershipStatus.ACTIVE) throw membershipNotFound();
        membership.setStatus(ProjectMembershipStatus.LEAVE_REQUESTED);
        Instant requestedAt = Instant.now();
        membership.setLeaveRequestedAt(requestedAt);
        membership.setDecidedBy(null);
        User member = user(currentUser.id());
        notifications.create(
            project.getOwnerId(),
            NotificationType.MEMBERSHIP,
            NotificationTemplates.MEMBERSHIP_LEAVE_REQUESTED,
            Map.of("projectName", project.getName(), "userName", member.getName()),
            "project",
            project.getId(),
            "membership-leave-requested:" + membership.getId() + ":" + requestedAt
        );
        return response(membership, project, member);
    }

    @Transactional
    public ProjectMembershipResponse decideLeave(
        AuthenticatedUser currentUser,
        Long projectId,
        Long membershipId,
        MembershipDecisionRequest request
    ) {
        Project project = projects.findByIdForUpdate(projectId).orElseThrow(ProjectAccessService::notFound);
        if (!project.getOwnerId().equals(currentUser.id())) throw ProjectAccessService.notFound();
        ProjectMembership membership = memberships.findByIdForUpdate(membershipId)
            .filter(row -> row.getProjectId().equals(projectId))
            .filter(row -> row.getStatus() == ProjectMembershipStatus.LEAVE_REQUESTED)
            .orElseThrow(ProjectMembershipService::membershipNotFound);
        if ("approved".equalsIgnoreCase(request.status())) {
            end(membership, ProjectMembershipStatus.LEFT, currentUser.id());
            cancelUnfinishedRegistrations(projectId, membership.getUserId(), currentUser.id());
        } else {
            membership.setStatus(ProjectMembershipStatus.ACTIVE);
            membership.setLeaveRequestedAt(null);
            membership.setDecidedBy(currentUser.id());
        }
        User member = user(membership.getUserId());
        notifications.create(
            member.getId(),
            NotificationType.MEMBERSHIP,
            "approved".equalsIgnoreCase(request.status())
                ? NotificationTemplates.MEMBERSHIP_LEAVE_APPROVED
                : NotificationTemplates.MEMBERSHIP_LEAVE_REJECTED,
            Map.of("projectName", project.getName()),
            "project",
            project.getId(),
            "membership-leave-decision:" + membership.getId() + ":" + membership.getStatus() + ":" + Instant.now()
        );
        return response(membership, project, member);
    }

    @Transactional
    public OkResponse remove(AuthenticatedUser currentUser, Long projectId, Long userId) {
        Project project = projects.findByIdForUpdate(projectId).orElseThrow(ProjectAccessService::notFound);
        if (!project.getOwnerId().equals(currentUser.id())) throw ProjectAccessService.notFound();
        ProjectMembership membership = memberships.findByProjectIdAndUserId(projectId, userId)
            .filter(row -> ProjectAccessService.PARTICIPATING.contains(row.getStatus()))
            .orElseThrow(ProjectMembershipService::membershipNotFound);
        end(membership, ProjectMembershipStatus.REMOVED, currentUser.id());
        cancelUnfinishedRegistrations(projectId, userId, currentUser.id());
        notifications.create(
            userId,
            NotificationType.MEMBERSHIP,
            NotificationTemplates.MEMBERSHIP_REMOVED,
            Map.of("projectName", project.getName()),
            "project",
            project.getId(),
            "membership-removed:" + membership.getId() + ":" + membership.getEndedAt()
        );
        return OkResponse.success();
    }

    private Project lockOwnedApproved(Long projectId, Long ownerId) {
        Project project = projects.findByIdForUpdate(projectId).orElseThrow(ProjectAccessService::notFound);
        if (!project.getOwnerId().equals(ownerId)) throw ProjectAccessService.notFound();
        access.requireApproved(project);
        return project;
    }

    private ProjectMembership preparePending(
        Project project,
        User target,
        Long requestedBy,
        ProjectMembershipRequestType type,
        String note
    ) {
        ProjectMembership membership = memberships.findByProjectIdAndUserId(project.getId(), target.getId())
            .orElseGet(ProjectMembership::new);
        if (membership.getId() != null
            && (membership.getStatus() == ProjectMembershipStatus.PENDING
                || ProjectAccessService.PARTICIPATING.contains(membership.getStatus()))) {
            throw new BusinessException(
                HttpStatus.CONFLICT,
                "MEMBERSHIP_ALREADY_EXISTS",
                "该用户已有成员关系或待处理申请"
            );
        }
        membership.setProjectId(project.getId());
        membership.setUserId(target.getId());
        membership.setRequestType(type);
        membership.setStatus(ProjectMembershipStatus.PENDING);
        membership.setNote(note);
        membership.setRequestedBy(requestedBy);
        membership.setRequestedAt(Instant.now());
        membership.setDecidedBy(null);
        membership.setJoinedAt(null);
        membership.setLeaveRequestedAt(null);
        membership.setEndedAt(null);
        return membership;
    }

    private void activate(ProjectMembership membership, Project project, Long decidedBy) {
        ensureCapacity(project);
        Instant now = Instant.now();
        membership.setStatus(ProjectMembershipStatus.ACTIVE);
        membership.setDecidedBy(decidedBy);
        membership.setJoinedAt(now);
        membership.setLeaveRequestedAt(null);
        membership.setEndedAt(null);
        memberships.saveAndFlush(membership);
        activityPolicies.enrollRequired(project.getId(), membership.getUserId());
        if (activeCount(project.getId()) >= project.getMemberLimit()) {
            project.setMemberRecruitmentEnabled(false);
            memberships.closePendingForFullProject(project.getId(), decidedBy, now);
        }
    }

    private void ensureCapacity(Project project) {
        if (activeCount(project.getId()) >= project.getMemberLimit()) {
            throw new BusinessException(
                HttpStatus.CONFLICT,
                "PROJECT_MEMBER_LIMIT_REACHED",
                "项目成员人数已达上限"
            );
        }
    }

    private long activeCount(Long projectId) {
        return memberships.countByProjectIdAndStatusIn(projectId, ProjectAccessService.PARTICIPATING);
    }

    private boolean canApply(Project project, ProjectMembership membership) {
        boolean alreadyParticipating = membership != null
            && (membership.getStatus() == ProjectMembershipStatus.PENDING
                || ProjectAccessService.PARTICIPATING.contains(membership.getStatus()));
        return project.isMemberRecruitmentEnabled()
            && !alreadyParticipating
            && activeCount(project.getId()) < project.getMemberLimit();
    }

    private void cancelUnfinishedRegistrations(Long projectId, Long userId, Long decidedBy) {
        LocalDate today = LocalDate.now();
        List<Long> unfinishedActivityIds = activities.findByProjectIdAndArchivedAtIsNullOrderByStartDateAsc(projectId).stream()
            .filter(activity -> effectiveEnd(activity).compareTo(today) >= 0)
            .map(Activity::getId)
            .toList();
        if (unfinishedActivityIds.isEmpty()) return;
        List<Registration> rows = registrations.findByUserIdAndActivityIdInAndStatusIn(
            userId,
            unfinishedActivityIds,
            List.of(RegistrationStatus.PENDING, RegistrationStatus.APPROVED)
        );
        Instant now = Instant.now();
        rows.forEach(registration -> {
            registration.setStatus(RegistrationStatus.CANCELLED);
            registration.setDecidedAt(now);
            registration.setDecidedBy(decidedBy);
        });
        registrations.saveAll(rows);
    }

    private LocalDate effectiveEnd(Activity activity) {
        return activity.getEndDate() == null ? activity.getStartDate() : activity.getEndDate();
    }

    private void end(ProjectMembership membership, ProjectMembershipStatus status, Long decidedBy) {
        membership.setStatus(status);
        membership.setDecidedBy(decidedBy);
        membership.setEndedAt(Instant.now());
        membership.setLeaveRequestedAt(null);
    }

    private void requirePendingForUser(
        ProjectMembership membership,
        Long userId,
        ProjectMembershipRequestType type
    ) {
        if (!membership.getUserId().equals(userId)) throw membershipNotFound();
        requirePending(membership, type);
    }

    private void requirePending(ProjectMembership membership, ProjectMembershipRequestType type) {
        if (membership.getRequestType() != type || membership.getStatus() != ProjectMembershipStatus.PENDING) {
            throw membershipNotFound();
        }
    }

    private boolean eligible(User user) {
        return user.getStatus() == UserStatus.ACTIVE && user.isEmailVerified();
    }

    private String normalizeNote(String note) {
        if (note == null || note.isBlank()) return null;
        return note.trim();
    }

    private User user(Long userId) {
        return users.findById(userId).orElseThrow(ProjectMembershipService::memberNotEligible);
    }

    private List<ProjectMembershipResponse> responses(List<ProjectMembership> rows) {
        Map<Long, Project> projectById = projects.findAllById(
            rows.stream().map(ProjectMembership::getProjectId).distinct().toList()
        ).stream().collect(Collectors.toMap(Project::getId, project -> project));
        return responses(rows, projectById);
    }

    private List<ProjectMembershipResponse> responses(
        List<ProjectMembership> rows,
        Map<Long, Project> projectById
    ) {
        Map<Long, User> userById = users.findAllById(
            rows.stream().map(ProjectMembership::getUserId).distinct().toList()
        ).stream().collect(Collectors.toMap(User::getId, user -> user));
        return rows.stream()
            .filter(row -> projectById.containsKey(row.getProjectId()) && userById.containsKey(row.getUserId()))
            .map(row -> response(row, projectById.get(row.getProjectId()), userById.get(row.getUserId())))
            .toList();
    }

    private ProjectMembershipResponse response(ProjectMembership row, Project project, User target) {
        return new ProjectMembershipResponse(
            row.getId(),
            String.valueOf(project.getId()),
            project.getName(),
            target.getId(),
            target.getName(),
            target.getEmail(),
            target.getStudentId(),
            row.getRequestType().apiValue(),
            row.getStatus().apiValue(),
            row.getNote(),
            row.getRequestedAt() == null ? null : row.getRequestedAt().toString()
        );
    }

    private String membershipEventKey(String event, ProjectMembership membership) {
        return "membership:" + event + ":" + membership.getId() + ":" + membership.getRequestedAt();
    }

    private static BusinessException memberNotEligible() {
        return new BusinessException(
            HttpStatus.BAD_REQUEST,
            "MEMBER_NOT_ELIGIBLE",
            "用户不存在或暂不可加入项目"
        );
    }

    private static BusinessException membershipNotFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "MEMBERSHIP_NOT_FOUND", "成员关系不存在");
    }
}
