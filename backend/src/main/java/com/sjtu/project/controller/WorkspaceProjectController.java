package com.sjtu.project.controller;

import com.sjtu.project.dto.ProjectSubmissionRequest;
import com.sjtu.project.dto.ScheduleCompletionRequest;
import com.sjtu.project.dto.WorkspaceProjectResponse;
import com.sjtu.project.dto.WorkspaceProjectStatsResponse;
import com.sjtu.project.service.WorkspaceProjectService;
import com.sjtu.superadmin.service.UploadAnomalyRecorder;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/workspace/projects")
public class WorkspaceProjectController {

    private final WorkspaceProjectService workspace;
    private final RateLimitService rateLimits;
    private final UploadAnomalyRecorder anomalies;

    public WorkspaceProjectController(
        WorkspaceProjectService workspace,
        RateLimitService rateLimits,
        UploadAnomalyRecorder anomalies
    ) {
        this.workspace = workspace;
        this.rateLimits = rateLimits;
        this.anomalies = anomalies;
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

    @PatchMapping("/{id}/schedule/{index}")
    public WorkspaceProjectResponse setScheduleCompletion(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id,
        @PathVariable int index,
        @Valid @RequestBody ScheduleCompletionRequest request
    ) {
        return workspace.setScheduleCompletion(currentUser, id, index, request.done());
    }

    @PostMapping(value = "/submit", consumes = MediaType.APPLICATION_JSON_VALUE)
    public WorkspaceProjectResponse submit(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @Valid @RequestBody ProjectSubmissionRequest request
    ) {
        return workspace.submitNew(currentUser, request, null, List.of());
    }

    @PostMapping(value = "/{id}/resubmit", consumes = MediaType.APPLICATION_JSON_VALUE)
    public WorkspaceProjectResponse resubmit(
        @AuthenticationPrincipal AuthenticatedUser currentUser, @PathVariable Long id,
        @Valid @RequestBody ProjectSubmissionRequest request
    ) {
        return workspace.resubmit(currentUser, id, request, null, List.of());
    }

    @PostMapping(value = "/submit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public WorkspaceProjectResponse submit(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @Valid @RequestPart("project") ProjectSubmissionRequest request,
        @RequestPart(value = "cover", required = false) MultipartFile cover,
        @RequestPart(value = "images", required = false) List<MultipartFile> images,
        HttpServletRequest servletRequest
    ) {
        return write(currentUser, null, request, cover, images, servletRequest);
    }

    @PostMapping(value = "/{id}/resubmit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public WorkspaceProjectResponse resubmit(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id,
        @Valid @RequestPart("project") ProjectSubmissionRequest request,
        @RequestPart(value = "cover", required = false) MultipartFile cover,
        @RequestPart(value = "images", required = false) List<MultipartFile> images,
        HttpServletRequest servletRequest
    ) {
        return write(currentUser, id, request, cover, images, servletRequest);
    }

    private WorkspaceProjectResponse write(
        AuthenticatedUser currentUser, Long id, ProjectSubmissionRequest request,
        MultipartFile cover, List<MultipartFile> images, HttpServletRequest servletRequest
    ) {
        String ip = servletRequest.getRemoteAddr();
        return anomalies.guard("project-submission", currentUser.id(), currentUser.user().getName(), ip, () -> {
            if (cover != null) rateLimits.checkProjectCoverUploadAllowed(ip, currentUser.id());
            if (images != null) {
                for (MultipartFile ignored : images) rateLimits.checkContentImageUploadAllowed(ip, currentUser.id());
            }
            return id == null ? workspace.submitNew(currentUser, request, cover, images)
                : workspace.resubmit(currentUser, id, request, cover, images);
        });
    }
}
