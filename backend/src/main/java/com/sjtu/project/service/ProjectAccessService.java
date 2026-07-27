package com.sjtu.project.service;

import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectMembershipStatus;
import com.sjtu.project.domain.ProjectReviewStatus;
import com.sjtu.project.repository.ProjectMembershipRepository;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.support.exception.BusinessException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class ProjectAccessService {

    public static final List<ProjectMembershipStatus> PARTICIPATING = List.of(
        ProjectMembershipStatus.ACTIVE,
        ProjectMembershipStatus.LEAVE_REQUESTED
    );

    private final ProjectRepository projects;
    private final ProjectMembershipRepository memberships;

    public ProjectAccessService(ProjectRepository projects, ProjectMembershipRepository memberships) {
        this.projects = projects;
        this.memberships = memberships;
    }

    public Project requireOwner(Long projectId, Long userId) {
        return projects.findByIdAndOwnerId(projectId, userId).orElseThrow(ProjectAccessService::notFound);
    }

    public Project requireParticipant(Long projectId, Long userId) {
        Project project = projects.findById(projectId).orElseThrow(ProjectAccessService::notFound);
        if (project.getOwnerId().equals(userId)) return project;
        return memberships.findByProjectIdAndUserId(projectId, userId)
            .filter(membership -> PARTICIPATING.contains(membership.getStatus()))
            .map(membership -> project)
            .orElseThrow(ProjectAccessService::notFound);
    }

    public boolean isOwner(Project project, Long userId) {
        return project.getOwnerId().equals(userId);
    }

    // 组队、活动、成果等运营动作统一以审核通过为前置门槛。
    public void requireApproved(Project project) {
        if (project.getReviewStatus() != ProjectReviewStatus.APPROVED) {
            throw new BusinessException(HttpStatus.CONFLICT, "PROJECT_NOT_APPROVED", "项目审核通过后才能执行该操作");
        }
    }

    public boolean isParticipant(Long projectId, Long userId) {
        return projects.findById(projectId)
            .map(project -> project.getOwnerId().equals(userId)
                || memberships.findByProjectIdAndUserId(projectId, userId)
                    .filter(membership -> PARTICIPATING.contains(membership.getStatus()))
                    .isPresent())
            .orElse(false);
    }

    public List<Project> listParticipating(Long userId) {
        List<Project> owned = projects.findByOwnerIdOrderByCreatedAtDesc(userId);
        List<Long> memberProjectIds = memberships.findProjectIdsByUserIdAndStatusIn(userId, PARTICIPATING);
        if (memberProjectIds.isEmpty()) return owned;
        java.util.Map<Long, Project> result = new java.util.LinkedHashMap<>();
        owned.forEach(project -> result.put(project.getId(), project));
        projects.findAllById(memberProjectIds).forEach(project -> result.putIfAbsent(project.getId(), project));
        return result.values().stream()
            .sorted(java.util.Comparator.comparing(Project::getCreatedAt).reversed())
            .toList();
    }

    public static BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "PROJECT_NOT_FOUND", "项目不存在");
    }
}
