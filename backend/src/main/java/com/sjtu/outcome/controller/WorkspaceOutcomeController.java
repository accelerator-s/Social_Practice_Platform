package com.sjtu.outcome.controller;

import com.sjtu.outcome.dto.OutcomeSubmitRequest;
import com.sjtu.outcome.dto.WorkspaceOutcomeResponse;
import com.sjtu.outcome.service.WorkspaceOutcomeService;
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

    public WorkspaceOutcomeController(WorkspaceOutcomeService workspace, RateLimitService rateLimits) {
        this.workspace = workspace;
        this.rateLimits = rateLimits;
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
        rateLimits.checkOutcomeUploadAllowed(servletRequest.getRemoteAddr(), currentUser.id());
        return workspace.submit(currentUser, projectId, request, resource, cover);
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
        rateLimits.checkOutcomeUploadAllowed(servletRequest.getRemoteAddr(), currentUser.id());
        return workspace.resubmit(currentUser, projectId, outcomeId, request, resource, cover);
    }
}
