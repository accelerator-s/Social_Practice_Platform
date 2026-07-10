package com.sjtu.project.controller;

import com.sjtu.project.dto.ProjectSaveRequest;
import com.sjtu.project.dto.WorkspaceProjectResponse;
import com.sjtu.project.dto.WorkspaceProjectStatsResponse;
import com.sjtu.project.service.WorkspaceProjectService;
import com.sjtu.support.security.AuthenticatedUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspace/projects")
public class WorkspaceProjectController {

    private final WorkspaceProjectService workspace;

    public WorkspaceProjectController(WorkspaceProjectService workspace) {
        this.workspace = workspace;
    }

    @GetMapping
    public List<WorkspaceProjectResponse> list(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return workspace.listMine(currentUser);
    }

    @GetMapping("/stats")
    public WorkspaceProjectStatsResponse stats(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return workspace.stats(currentUser);
    }

    @GetMapping("/{id}")
    public WorkspaceProjectResponse detail(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id
    ) {
        return workspace.getMine(currentUser, id);
    }

    @PostMapping
    public WorkspaceProjectResponse create(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @Valid @RequestBody ProjectSaveRequest request
    ) {
        return workspace.create(currentUser, request);
    }

    @PutMapping("/{id}")
    public WorkspaceProjectResponse update(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id,
        @Valid @RequestBody ProjectSaveRequest request
    ) {
        return workspace.update(currentUser, id, request);
    }

    @PostMapping("/{id}/submit")
    public WorkspaceProjectResponse submit(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id
    ) {
        return workspace.submit(currentUser, id);
    }
}
