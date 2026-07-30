package com.sjtu.outcome.service;

import com.sjtu.outcome.domain.Outcome;
import com.sjtu.outcome.domain.OutcomeReviewStatus;
import com.sjtu.outcome.domain.OutcomeType;
import com.sjtu.outcome.dto.OutcomeSubmitRequest;
import com.sjtu.outcome.dto.WorkspaceOutcomeResponse;
import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.outcome.service.OutcomeFileStorageService.StoredFile;
import com.sjtu.project.domain.Project;
import com.sjtu.project.service.ProjectAccessService;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

// 项目成员提交 / 重新提交自己的成果，提交后进入待审状态。
@Service
public class WorkspaceOutcomeService {

    private final OutcomeRepository outcomes;
    private final PermissionService permissions;
    private final ProjectAccessService access;
    private final OutcomeFileStorageService files;

    public WorkspaceOutcomeService(
        OutcomeRepository outcomes,
        PermissionService permissions,
        ProjectAccessService access,
        OutcomeFileStorageService files
    ) {
        this.outcomes = outcomes;
        this.permissions = permissions;
        this.access = access;
        this.files = files;
    }

    @Transactional
    public WorkspaceOutcomeResponse submit(
        AuthenticatedUser currentUser,
        Long projectId,
        OutcomeSubmitRequest request,
        MultipartFile resource,
        MultipartFile cover
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.OUTCOME_CREATE_OWN);
        requireParticipant(currentUser, projectId);
        Outcome outcome = new Outcome();
        outcome.setProjectId(projectId);
        outcome.setSubmitterId(currentUser.id());
        OutcomeType type = apply(outcome, request);
        outcome.setReviewStatus(OutcomeReviewStatus.PENDING);
        outcomes.saveAndFlush(outcome);
        replaceResource(outcome, type, resource, true);
        replaceCover(outcome, cover);
        return WorkspaceOutcomeResponse.from(outcomes.save(outcome), currentUser.id());
    }

    @Transactional
    public WorkspaceOutcomeResponse resubmit(
        AuthenticatedUser currentUser,
        Long projectId,
        Long outcomeId,
        OutcomeSubmitRequest request,
        MultipartFile resource,
        MultipartFile cover
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.OUTCOME_CREATE_OWN);
        requireParticipant(currentUser, projectId);
        Outcome outcome = outcomes.findByIdAndProjectIdAndSubmitterIdForUpdate(
                outcomeId,
                projectId,
                currentUser.id()
            )
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "OUTCOME_NOT_FOUND",
                "成果不存在"));
        if (outcome.getReviewStatus() != OutcomeReviewStatus.REJECTED) {
            throw new BusinessException(HttpStatus.CONFLICT, "OUTCOME_NOT_RESUBMITTABLE",
                "仅被驳回的成果可重新提交");
        }
        OutcomeType previousType = outcome.getType();
        OutcomeType type = apply(outcome, request);
        boolean resourceRequired = outcome.getResourceStorageKey() == null || type != previousType;
        replaceResource(outcome, type, resource, resourceRequired);
        replaceCover(outcome, cover);
        outcome.setReviewStatus(OutcomeReviewStatus.PENDING);
        outcome.setSubmittedAt(Instant.now());
        outcome.setReviewedAt(null);
        outcome.setReviewerId(null);
        outcome.setReviewNote(null);
        return WorkspaceOutcomeResponse.from(outcomes.save(outcome), currentUser.id());
    }

    private Project requireParticipant(AuthenticatedUser currentUser, Long projectId) {
        Project project = access.requireParticipant(projectId, currentUser.id());
        access.requireApproved(project);
        return project;
    }

    private OutcomeType apply(Outcome outcome, OutcomeSubmitRequest request) {
        String title = request.title().trim();
        String description = request.description() == null ? "" : request.description().trim();
        OutcomeType type = OutcomeType.fromApi(request.type());
        if (type == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_OUTCOME_TYPE",
                "无效的成果类型");
        }
        if (title.length() > 120 || description.length() > 2000) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_OUTCOME",
                "成果信息过长");
        }
        outcome.setTitle(title);
        outcome.setType(type);
        outcome.setDescription(description.isEmpty() ? null : description);
        return type;
    }

    private void replaceResource(
        Outcome outcome,
        OutcomeType type,
        MultipartFile resource,
        boolean required
    ) {
        if (resource == null || resource.isEmpty()) {
            if (required) {
                throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "OUTCOME_RESOURCE_REQUIRED",
                    "请选择与成果类型匹配的文件"
                );
            }
            return;
        }
        String previous = outcome.getResourceStorageKey();
        StoredFile stored = files.storeResource(outcome.getId(), type, resource);
        outcome.setResourceStorageKey(stored.storageKey());
        outcome.setResourceOriginalName(stored.originalName());
        outcome.setResourceMediaType(stored.mediaType());
        outcome.setResourceSize(stored.size());
        outcome.setUrl(null);
        scheduleReplacement(previous, stored.storageKey());
    }

    private void replaceCover(Outcome outcome, MultipartFile cover) {
        if (cover == null || cover.isEmpty()) return;
        String previous = outcome.getCoverStorageKey();
        StoredFile stored = files.storeCover(outcome.getId(), cover);
        outcome.setCoverStorageKey(stored.storageKey());
        outcome.setCover(null);
        scheduleReplacement(previous, stored.storageKey());
    }

    private void scheduleReplacement(String previous, String stored) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            files.delete(previous);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == TransactionSynchronization.STATUS_COMMITTED) {
                    files.delete(previous);
                } else {
                    files.delete(stored);
                }
            }
        });
    }
}
