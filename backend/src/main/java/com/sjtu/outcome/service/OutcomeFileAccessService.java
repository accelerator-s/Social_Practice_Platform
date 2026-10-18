package com.sjtu.outcome.service;

import com.sjtu.outcome.domain.Outcome;
import com.sjtu.outcome.domain.OutcomeReviewStatus;
import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectListingStatus;
import com.sjtu.project.domain.ProjectReviewStatus;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.project.service.ProjectAccessService;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutcomeFileAccessService {

    private final OutcomeRepository outcomes;
    private final ProjectRepository projects;
    private final PermissionService permissions;
    private final OutcomeFileStorageService storage;
    private final ProjectAccessService projectAccess;

    public OutcomeFileAccessService(
        OutcomeRepository outcomes,
        ProjectRepository projects,
        PermissionService permissions,
        OutcomeFileStorageService storage,
        ProjectAccessService projectAccess
    ) {
        this.outcomes = outcomes;
        this.projects = projects;
        this.permissions = permissions;
        this.storage = storage;
        this.projectAccess = projectAccess;
    }

    @Transactional(readOnly = true)
    public Download resource(AuthenticatedUser currentUser, Long outcomeId) {
        Outcome outcome = requireReadable(currentUser, outcomeId);
        if (outcome.getResourceStorageKey() == null) throw notFound();
        Resource resource = storage.open(outcome.getResourceStorageKey());
        String fileName = outcome.getResourceOriginalName() == null
            ? "outcome-" + outcomeId
            : outcome.getResourceOriginalName();
        return new Download(
            resource,
            outcome.getResourceMediaType(),
            fileName,
            outcome.getResourceSize() == null ? contentLength(resource) : outcome.getResourceSize(),
            !outcome.getResourceMediaType().startsWith("image/") && !outcome.getResourceMediaType().startsWith("video/")
        );
    }

    @Transactional(readOnly = true)
    public Download cover(AuthenticatedUser currentUser, Long outcomeId) {
        Outcome outcome = requireReadable(currentUser, outcomeId);
        if (outcome.getCoverStorageKey() == null) throw notFound();
        Resource resource = storage.open(outcome.getCoverStorageKey());
        return new Download(resource, "image/jpeg", "outcome-" + outcomeId + "-cover.jpg",
            contentLength(resource), false);
    }

    private Outcome requireReadable(AuthenticatedUser currentUser, Long outcomeId) {
        permissions.requireAuthenticated(currentUser);
        Outcome outcome = outcomes.findById(outcomeId).orElseThrow(OutcomeFileAccessService::notFound);
        Project project = projects.findById(outcome.getProjectId())
            .orElseThrow(OutcomeFileAccessService::notFound);
        boolean published = outcome.getReviewStatus() == OutcomeReviewStatus.APPROVED
            && project.getReviewStatus() == ProjectReviewStatus.APPROVED
            && project.getListingStatus() == ProjectListingStatus.ONLINE;
        // 项目成员在管理页能看到全队成果条目，文件权限与之保持一致。
        boolean privileged = outcome.getSubmitterId().equals(currentUser.id())
            || permissions.isAdmin(currentUser)
            || projectAccess.isParticipant(project.getId(), currentUser.id());
        if (!published && !privileged) throw notFound();
        return outcome;
    }

    private long contentLength(Resource resource) {
        try {
            return resource.contentLength();
        } catch (Exception exception) {
            throw notFound();
        }
    }

    private static BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "OUTCOME_FILE_NOT_FOUND", "成果文件不存在");
    }

    public record Download(
        Resource resource,
        String mediaType,
        String fileName,
        long size,
        boolean attachment
    ) {
    }
}
