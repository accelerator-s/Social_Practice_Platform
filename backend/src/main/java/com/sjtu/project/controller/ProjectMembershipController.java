package com.sjtu.project.controller;

import com.sjtu.auth.dto.OkResponse;
import com.sjtu.project.dto.MemberInvitationRequest;
import com.sjtu.project.dto.MemberLimitRequest;
import com.sjtu.project.dto.CurrentProjectMembershipResponse;
import com.sjtu.project.dto.MembershipApplicationRequest;
import com.sjtu.project.dto.MembershipDecisionRequest;
import com.sjtu.project.dto.ProjectMembershipResponse;
import com.sjtu.project.dto.RecruitmentSettingsRequest;
import com.sjtu.project.service.ProjectMembershipService;
import com.sjtu.support.security.AuthenticatedUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ProjectMembershipController {

    private final ProjectMembershipService memberships;

    public ProjectMembershipController(ProjectMembershipService memberships) {
        this.memberships = memberships;
    }

    @PostMapping("/locations/{projectId}/membership-applications")
    public ProjectMembershipResponse apply(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId,
        @Valid @RequestBody MembershipApplicationRequest request
    ) {
        return memberships.apply(currentUser, projectId, request);
    }

    @GetMapping("/locations/{projectId}/membership")
    public CurrentProjectMembershipResponse current(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId
    ) {
        return memberships.current(currentUser, projectId);
    }

    @GetMapping("/workspace/project-invitations")
    public List<ProjectMembershipResponse> invitations(
        @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return memberships.invitations(currentUser);
    }

    @PostMapping("/workspace/project-invitations/{membershipId}/accept")
    public ProjectMembershipResponse acceptInvitation(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long membershipId
    ) {
        return memberships.acceptInvitation(currentUser, membershipId);
    }

    @PostMapping("/workspace/project-invitations/{membershipId}/decline")
    public ProjectMembershipResponse declineInvitation(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long membershipId
    ) {
        return memberships.declineInvitation(currentUser, membershipId);
    }

    @PutMapping("/workspace/projects/{projectId}/recruitment")
    public OkResponse setRecruitment(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId,
        @Valid @RequestBody RecruitmentSettingsRequest request
    ) {
        return memberships.setRecruitment(currentUser, projectId, request);
    }

    @PutMapping("/workspace/projects/{projectId}/member-limit")
    public OkResponse setMemberLimit(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId,
        @Valid @RequestBody MemberLimitRequest request
    ) {
        return memberships.setMemberLimit(currentUser, projectId, request);
    }

    @PostMapping("/workspace/projects/{projectId}/member-invitations")
    public ProjectMembershipResponse invite(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId,
        @Valid @RequestBody MemberInvitationRequest request
    ) {
        return memberships.invite(currentUser, projectId, request);
    }

    @GetMapping("/workspace/projects/{projectId}/member-invitations")
    public List<ProjectMembershipResponse> memberInvitations(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId
    ) {
        return memberships.invitations(currentUser, projectId);
    }

    @DeleteMapping("/workspace/projects/{projectId}/member-invitations/{membershipId}")
    public OkResponse withdrawInvitation(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId,
        @PathVariable Long membershipId
    ) {
        return memberships.withdrawInvitation(currentUser, projectId, membershipId);
    }

    @GetMapping("/workspace/projects/{projectId}/membership-applications")
    public List<ProjectMembershipResponse> applications(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId
    ) {
        return memberships.applications(currentUser, projectId);
    }

    @PostMapping("/workspace/projects/{projectId}/membership-applications/{membershipId}/decision")
    public ProjectMembershipResponse decideApplication(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId,
        @PathVariable Long membershipId,
        @Valid @RequestBody MembershipDecisionRequest request
    ) {
        return memberships.decideApplication(currentUser, projectId, membershipId, request);
    }

    @PostMapping("/workspace/projects/{projectId}/leave")
    public ProjectMembershipResponse requestLeave(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId
    ) {
        return memberships.requestLeave(currentUser, projectId);
    }

    @PostMapping("/workspace/projects/{projectId}/leave-requests/{membershipId}/decision")
    public ProjectMembershipResponse decideLeave(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId,
        @PathVariable Long membershipId,
        @Valid @RequestBody MembershipDecisionRequest request
    ) {
        return memberships.decideLeave(currentUser, projectId, membershipId, request);
    }

    @DeleteMapping("/workspace/projects/{projectId}/members/{userId}")
    public OkResponse remove(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId,
        @PathVariable Long userId
    ) {
        return memberships.remove(currentUser, projectId, userId);
    }
}
