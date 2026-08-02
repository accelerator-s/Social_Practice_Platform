package com.sjtu.project.controller;

import com.sjtu.project.dto.ContentImageResponse;
import com.sjtu.project.dto.ProjectSaveRequest;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public WorkspaceProjectResponse create(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @Valid @RequestBody ProjectSaveRequest request
    ) {
        return workspace.create(currentUser, request);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public WorkspaceProjectResponse createWithCover(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @Valid @RequestPart("project") ProjectSaveRequest request,
        @RequestPart("cover") MultipartFile cover,
        HttpServletRequest servletRequest
    ) {
        String ip = servletRequest.getRemoteAddr();
        return anomalies.guard("project-cover", currentUser.id(), currentUser.user().getName(), ip, () -> {
            rateLimits.checkProjectCoverUploadAllowed(ip, currentUser.id());
            return workspace.create(currentUser, request, cover);
        });
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public WorkspaceProjectResponse update(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id,
        @Valid @RequestBody ProjectSaveRequest request
    ) {
        return workspace.update(currentUser, id, request);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public WorkspaceProjectResponse updateWithCover(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id,
        @Valid @RequestPart("project") ProjectSaveRequest request,
        @RequestPart("cover") MultipartFile cover,
        HttpServletRequest servletRequest
    ) {
        String ip = servletRequest.getRemoteAddr();
        return anomalies.guard("project-cover", currentUser.id(), currentUser.user().getName(), ip, () -> {
            rateLimits.checkProjectCoverUploadAllowed(ip, currentUser.id());
            return workspace.update(currentUser, id, request, cover);
        });
    }

    @PostMapping(value = "/{id}/content-images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ContentImageResponse uploadContentImage(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id,
        @RequestPart("image") MultipartFile image,
        HttpServletRequest servletRequest
    ) {
        String ip = servletRequest.getRemoteAddr();
        return anomalies.guard("content-image", currentUser.id(), currentUser.user().getName(), ip, () -> {
            rateLimits.checkContentImageUploadAllowed(ip, currentUser.id());
            return workspace.uploadContentImage(currentUser, id, image);
        });
    }

    @PostMapping("/{id}/submit")
    public WorkspaceProjectResponse submit(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id
    ) {
        return workspace.submit(currentUser, id);
    }
}
