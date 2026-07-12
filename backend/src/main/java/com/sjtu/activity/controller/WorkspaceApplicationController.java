package com.sjtu.activity.controller;

import com.sjtu.activity.dto.ApplicationDecisionRequest;
import com.sjtu.activity.dto.ApplicationResponse;
import com.sjtu.activity.service.WorkspaceActivityService;
import com.sjtu.support.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspace/projects/{projectId}/applications")
public class WorkspaceApplicationController {

    private final WorkspaceActivityService workspace;

    public WorkspaceApplicationController(WorkspaceActivityService workspace) {
        this.workspace = workspace;
    }

    @PatchMapping("/{applicationId}")
    public ApplicationResponse decide(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId,
        @PathVariable Long applicationId,
        @Valid @RequestBody ApplicationDecisionRequest request
    ) {
        return workspace.decideApplication(currentUser, projectId, applicationId, request);
    }
}
