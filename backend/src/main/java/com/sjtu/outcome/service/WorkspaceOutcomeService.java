package com.sjtu.outcome.service;

import com.sjtu.outcome.domain.Outcome;
import com.sjtu.outcome.domain.OutcomeReviewStatus;
import com.sjtu.outcome.domain.OutcomeType;
import com.sjtu.outcome.dto.OutcomeSubmitRequest;
import com.sjtu.outcome.dto.WorkspaceOutcomeResponse;
import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.project.domain.Project;
import com.sjtu.project.service.ProjectAccessService;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import java.time.Instant;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 项目成员提交 / 重新提交自己的成果，提交后进入待审状态。
@Service
public class WorkspaceOutcomeService {

    // 只接受 http(s) 绝对地址或站内相对路径，挡掉 javascript: 之类可执行协议。
    private static final Pattern SAFE_URL = Pattern.compile("^(https?://|/).+");

    private final OutcomeRepository outcomes;
    private final PermissionService permissions;
    private final ProjectAccessService access;

    public WorkspaceOutcomeService(
        OutcomeRepository outcomes,
        PermissionService permissions,
        ProjectAccessService access
    ) {
        this.outcomes = outcomes;
        this.permissions = permissions;
        this.access = access;
    }

    @Transactional
    public WorkspaceOutcomeResponse submit(
        AuthenticatedUser currentUser,
        Long projectId,
        OutcomeSubmitRequest request
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.OUTCOME_CREATE_OWN);
        requireParticipant(currentUser, projectId);
        Outcome outcome = new Outcome();
        outcome.setProjectId(projectId);
        outcome.setSubmitterId(currentUser.id());
        apply(outcome, request);
        outcome.setReviewStatus(OutcomeReviewStatus.PENDING);
        return WorkspaceOutcomeResponse.from(outcomes.save(outcome), currentUser.id());
    }

    @Transactional
    public WorkspaceOutcomeResponse resubmit(
        AuthenticatedUser currentUser,
        Long projectId,
        Long outcomeId,
        OutcomeSubmitRequest request
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.OUTCOME_CREATE_OWN);
        requireParticipant(currentUser, projectId);
        Outcome outcome = outcomes.findByIdAndProjectIdAndSubmitterIdForUpdate(
                outcomeId,
                projectId,
                currentUser.id()
            )
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "OUTCOME_NOT_FOUND",
                "\u6210\u679c\u4e0d\u5b58\u5728"));
        if (outcome.getReviewStatus() != OutcomeReviewStatus.REJECTED) {
            throw new BusinessException(HttpStatus.CONFLICT, "OUTCOME_NOT_RESUBMITTABLE",
                "\u4ec5\u88ab\u9a73\u56de\u7684\u6210\u679c\u53ef\u91cd\u65b0\u63d0\u4ea4");
        }
        apply(outcome, request);
        outcome.setReviewStatus(OutcomeReviewStatus.PENDING);
        outcome.setSubmittedAt(Instant.now());
        outcome.setReviewedAt(null);
        outcome.setReviewerId(null);
        outcome.setReviewNote(null);
        return WorkspaceOutcomeResponse.from(outcomes.save(outcome), currentUser.id());
    }

    private Project requireParticipant(AuthenticatedUser currentUser, Long projectId) {
        return access.requireParticipant(projectId, currentUser.id());
    }

    private void apply(Outcome outcome, OutcomeSubmitRequest request) {
        String title = request.title().trim();
        String url = request.url().trim();
        String cover = request.cover() == null ? "" : request.cover().trim();
        String description = request.description() == null ? "" : request.description().trim();
        OutcomeType type = OutcomeType.fromApi(request.type());
        if (type == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_OUTCOME_TYPE",
                "\u65e0\u6548\u7684\u6210\u679c\u7c7b\u578b");
        }
        if (title.length() > 120 || url.length() > 500 || cover.length() > 500 || description.length() > 2000) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_OUTCOME",
                "\u6210\u679c\u4fe1\u606f\u8fc7\u957f");
        }
        if (!SAFE_URL.matcher(url).matches() || (!cover.isEmpty() && !SAFE_URL.matcher(cover).matches())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_URL",
                "\u94fe\u63a5\u683c\u5f0f\u4e0d\u5408\u6cd5");
        }
        outcome.setTitle(title);
        outcome.setType(type);
        outcome.setUrl(url);
        outcome.setCover(cover.isEmpty() ? null : cover);
        outcome.setDescription(description.isEmpty() ? null : description);
    }
}
