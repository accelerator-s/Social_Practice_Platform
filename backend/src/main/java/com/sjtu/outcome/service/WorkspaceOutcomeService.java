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
    private final OutcomeCategoryService categories;

    public WorkspaceOutcomeService(
        OutcomeRepository outcomes,
        PermissionService permissions,
        ProjectAccessService access,
        OutcomeFileStorageService files,
        OutcomeCategoryService categories
    ) {
        this.outcomes = outcomes;
        this.permissions = permissions;
        this.access = access;
        this.files = files;
        this.categories = categories;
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
        if (type != previousType && (cover == null || cover.isEmpty())) {
            // 类型变化时，旧封面不能继续覆盖新成果的缩略图。
            scheduleReplacement(outcome.getCoverStorageKey(), null);
            outcome.setCoverStorageKey(null);
            outcome.setCover(null);
        }
        replaceCover(outcome, cover);
        outcome.setReviewStatus(OutcomeReviewStatus.PENDING);
        outcome.setSubmittedAt(Instant.now());
        outcome.setReviewedAt(null);
        outcome.setReviewerId(null);
        outcome.setReviewNote(null);
        return WorkspaceOutcomeResponse.from(outcomes.save(outcome), currentUser.id());
    }

    @Transactional
    public java.util.List<WorkspaceOutcomeResponse> submitBatch(AuthenticatedUser user, Long projectId,
            OutcomeSubmitRequest request, java.util.List<MultipartFile> resources) {
        permissions.requirePermission(user, PermissionKeys.OUTCOME_CREATE_OWN);
        requireParticipant(user, projectId);
        if (resources == null || resources.isEmpty() || resources.size() > 20
                || resources.stream().mapToLong(MultipartFile::getSize).sum() > 100L * 1024 * 1024)
            throw invalid("每批请提交 1–20 个文件，总大小不超过 100MB");
        OutcomeType type = OutcomeType.fromApi(request.type());
        if (type == null || type == OutcomeType.TEXT || type == OutcomeType.LINK) throw invalid("批量提交仅支持文件成果");
        java.util.List<WorkspaceOutcomeResponse> result = new java.util.ArrayList<>();
        for (MultipartFile file : resources) {
            String name = file.getOriginalFilename() == null ? request.title() : file.getOriginalFilename().replace('\\', '/');
            name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}]", "").trim();
            if (name.isEmpty()) name = request.title();
            String title = resources.size() == 1 ? request.title() : name.substring(0, Math.min(120, name.length()));
            try {
                result.add(submit(user, projectId, new OutcomeSubmitRequest(title, request.type(), request.description(),
                    request.categoryId(), null, null), file, null));
            } catch (BusinessException failure) {
                throw new BusinessException(failure.status(), failure.error(),
                    "第 " + (result.size() + 1) + " 个文件（" + title + "）：" + failure.getMessage() + "。本批未提交");
            }
        }
        return result;
    }

    private BusinessException invalid(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_OUTCOME", message);
    }

    private String safeLink(String value) {
        try {
            String url = value == null ? "" : value.trim();
            java.net.URI uri = new java.net.URI(url);
            if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                || uri.getHost() == null || uri.getUserInfo() != null || url.length() > 500
                || url.contains("\\")) throw new IllegalArgumentException();
            String normalized = uri.toASCIIString();
            if (normalized.length() > 500) throw new IllegalArgumentException();
            return normalized;
        } catch (Exception exception) { throw invalid("请填写完整的 HTTP 或 HTTPS 新闻 / 网站链接"); }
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
        if (title.isBlank()) throw invalid("请填写成果标题");
        outcome.setCategory(request.categoryId() == null ? null : categories.require(outcome.getProjectId(), request.categoryId()));
        String content = request.content() == null ? "" : request.content().trim();
        if (content.length() > 100000) throw invalid("正文不能超过 100000 个字符");
        if (type == OutcomeType.TEXT && content.isBlank()) throw invalid("请填写文字成果正文");
        outcome.setContent(type == OutcomeType.TEXT ? content : null);
        outcome.setUrl(type == OutcomeType.LINK ? safeLink(request.url()) : null);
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
        if (type == OutcomeType.TEXT || type == OutcomeType.LINK) {
            if (resource != null && !resource.isEmpty()) throw invalid("文字和链接成果不接受附件，请选择文档类型");
            scheduleReplacement(outcome.getResourceStorageKey(), null);
            outcome.setResourceStorageKey(null);
            outcome.setResourceOriginalName(null);
            outcome.setResourceMediaType(null);
            outcome.setResourceSize(null);
            outcome.setDocumentText(null);
            return;
        }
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
        outcome.setDocumentText(stored.documentText());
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
