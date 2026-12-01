package com.sjtu.outcome.controller;

import com.sjtu.outcome.dto.OutcomeSubmitRequest;
import com.sjtu.outcome.dto.WorkspaceOutcomeResponse;
import com.sjtu.outcome.service.WorkspaceOutcomeService;
import com.sjtu.superadmin.service.UploadAnomalyRecorder;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/workspace/projects/{projectId}/outcomes")
public class WorkspaceOutcomeController {

    private final WorkspaceOutcomeService workspace;
    private final RateLimitService rateLimits;
    private final UploadAnomalyRecorder anomalies;

    public WorkspaceOutcomeController(
        WorkspaceOutcomeService workspace,
        RateLimitService rateLimits,
        UploadAnomalyRecorder anomalies
    ) {
        this.workspace = workspace;
        this.rateLimits = rateLimits;
        this.anomalies = anomalies;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public WorkspaceOutcomeResponse submit(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId,
        @Valid @RequestPart("outcome") OutcomeSubmitRequest request,
        @RequestPart(value = "resource", required = false) MultipartFile resource,
        @RequestPart(value = "cover", required = false) MultipartFile cover,
        HttpServletRequest servletRequest
    ) {
        String ip = servletRequest.getRemoteAddr();
        return anomalies.guard("outcome", currentUser.id(), currentUser.user().getName(), ip, () -> {
            rateLimits.checkOutcomeUploadAllowed(ip, currentUser.id());
            return workspace.submit(currentUser, projectId, request, resource, cover);
        });
    }

    @PostMapping(value = "/batch", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public java.util.List<WorkspaceOutcomeResponse> batch(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId,
        @Valid @RequestPart("outcome") OutcomeSubmitRequest request,
        @RequestPart("resources") java.util.List<MultipartFile> resources,
        HttpServletRequest servletRequest
    ) {
        String ip = servletRequest.getRemoteAddr();
        return anomalies.guard("outcome", currentUser.id(), currentUser.user().getName(), ip, () -> {
            rateLimits.checkOutcomeUploadAllowed(ip, currentUser.id());
            return workspace.submitBatch(currentUser, projectId, request, resources);
        });
    }

    @PostMapping(value = "/{outcomeId}/resubmit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public WorkspaceOutcomeResponse resubmit(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId,
        @PathVariable Long outcomeId,
        @Valid @RequestPart("outcome") OutcomeSubmitRequest request,
        @RequestPart(value = "resource", required = false) MultipartFile resource,
        @RequestPart(value = "cover", required = false) MultipartFile cover,
        HttpServletRequest servletRequest
    ) {
        String ip = servletRequest.getRemoteAddr();
        return anomalies.guard("outcome", currentUser.id(), currentUser.user().getName(), ip, () -> {
            rateLimits.checkOutcomeUploadAllowed(ip, currentUser.id());
            return workspace.resubmit(currentUser, projectId, outcomeId, request, resource, cover);
        });
    }
}
