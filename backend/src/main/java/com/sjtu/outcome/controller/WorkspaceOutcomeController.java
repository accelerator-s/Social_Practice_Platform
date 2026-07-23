package com.sjtu.outcome.controller;

import com.sjtu.outcome.dto.OutcomeSubmitRequest;
import com.sjtu.outcome.dto.WorkspaceOutcomeResponse;
import com.sjtu.outcome.service.WorkspaceOutcomeService;
import com.sjtu.support.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspace/projects/{projectId}/outcomes")
public class WorkspaceOutcomeController {

    private final WorkspaceOutcomeService workspace;

    public WorkspaceOutcomeController(WorkspaceOutcomeService workspace) {
        this.workspace = workspace;
    }

    @PostMapping
    public WorkspaceOutcomeResponse submit(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId,
        @Valid @RequestBody OutcomeSubmitRequest request
    ) {
        return workspace.submit(currentUser, projectId, request);
    }

    @PostMapping("/{outcomeId}/resubmit")
    public WorkspaceOutcomeResponse resubmit(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId,
        @PathVariable Long outcomeId,
        @Valid @RequestBody OutcomeSubmitRequest request
    ) {
        return workspace.resubmit(currentUser, projectId, outcomeId, request);
    }
}
