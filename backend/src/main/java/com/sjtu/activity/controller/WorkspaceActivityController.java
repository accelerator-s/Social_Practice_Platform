package com.sjtu.activity.controller;

import com.sjtu.activity.dto.ActivityResponse;
import com.sjtu.activity.dto.ActivitySaveRequest;
import com.sjtu.activity.service.WorkspaceActivityService;
import com.sjtu.auth.dto.OkResponse;
import com.sjtu.support.security.AuthenticatedUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspace/projects/{projectId}/activities")
public class WorkspaceActivityController {

    private final WorkspaceActivityService workspace;

    public WorkspaceActivityController(WorkspaceActivityService workspace) {
        this.workspace = workspace;
    }

    @GetMapping
    public List<ActivityResponse> list(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId
    ) {
        return workspace.list(currentUser, projectId);
    }

    @PostMapping
    public ActivityResponse create(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId,
        @Valid @RequestBody ActivitySaveRequest request
    ) {
        return workspace.create(currentUser, projectId, request);
    }

    @PutMapping("/{activityId}")
    public ActivityResponse update(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId,
        @PathVariable Long activityId,
        @Valid @RequestBody ActivitySaveRequest request
    ) {
        return workspace.update(currentUser, projectId, activityId, request);
    }

    // 前端 http 工具默认解析 JSON 响应体，删除也回一个 ok 标记而不是空体。
    @DeleteMapping("/{activityId}")
    public OkResponse delete(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long projectId,
        @PathVariable Long activityId
    ) {
        workspace.delete(currentUser, projectId, activityId);
        return OkResponse.success();
    }
}
