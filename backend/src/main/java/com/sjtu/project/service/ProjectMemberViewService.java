package com.sjtu.project.service;

import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectMembership;
import com.sjtu.project.dto.ProjectMemberResponse;
import com.sjtu.project.repository.ProjectMembershipRepository;
import com.sjtu.user.domain.User;
import com.sjtu.user.repository.UserRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class ProjectMemberViewService {

    private final ProjectMembershipRepository memberships;
    private final UserRepository users;

    public ProjectMemberViewService(ProjectMembershipRepository memberships, UserRepository users) {
        this.memberships = memberships;
        this.users = users;
    }

    public Map<Long, List<ProjectMemberResponse>> forProjects(
        List<Project> projects,
        Long viewerId,
        boolean privileged
    ) {
        if (projects.isEmpty()) return Map.of();
        List<Long> projectIds = projects.stream().map(Project::getId).toList();
        List<ProjectMembership> rows = memberships.findByProjectIdInAndStatusInOrderByCreatedAtAsc(
            projectIds,
            ProjectAccessService.PARTICIPATING
        );
        List<Long> userIds = new ArrayList<>();
        projects.forEach(project -> userIds.add(project.getOwnerId()));
        rows.forEach(row -> userIds.add(row.getUserId()));
        Map<Long, User> userById = users.findAllById(userIds).stream()
            .collect(Collectors.toMap(User::getId, user -> user, (left, right) -> left));

        Map<Long, List<ProjectMembership>> byProject = rows.stream()
            .collect(Collectors.groupingBy(ProjectMembership::getProjectId));
        Map<Long, List<ProjectMemberResponse>> result = new HashMap<>();
        for (Project project : projects) {
            boolean canSeeIdentity = privileged || project.getOwnerId().equals(viewerId);
            List<ProjectMemberResponse> list = new ArrayList<>();
            User owner = userById.get(project.getOwnerId());
            if (owner != null) list.add(response(null, owner, "owner", "active", canSeeIdentity));
            for (ProjectMembership membership : byProject.getOrDefault(project.getId(), List.of())) {
                User user = userById.get(membership.getUserId());
                if (user != null) {
                    list.add(response(membership.getId(), user, "member", membership.getStatus().apiValue(), canSeeIdentity));
                }
            }
            result.put(project.getId(), List.copyOf(list));
        }
        return result;
    }

    private ProjectMemberResponse response(Long membershipId, User user, String role, String status, boolean identityVisible) {
        return new ProjectMemberResponse(
            membershipId,
            user.getId(),
            user.getName(),
            identityVisible ? user.getStudentId() : null,
            identityVisible ? user.getEmail() : null,
            role,
            status
        );
    }
}
