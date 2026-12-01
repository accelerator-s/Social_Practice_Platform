package com.sjtu.project.controller;

import com.sjtu.project.dto.ListingStatusRequest;
import com.sjtu.project.dto.LocationImageRequest;
import com.sjtu.project.dto.ManagedProjectResponse;
import com.sjtu.project.dto.MapConfigRequest;
import com.sjtu.project.dto.PublishedProjectResponse;
import com.sjtu.project.service.AdminProjectOperationService;
import com.sjtu.support.security.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

// 平台运营：项目管理（上下架）与首页地图配置（策展）。
@RestController
@RequestMapping("/api/admin/projects")
public class AdminProjectOperationController {

    private final AdminProjectOperationService operation;

    public AdminProjectOperationController(AdminProjectOperationService operation) {
        this.operation = operation;
    }

    @GetMapping("/managed")
    public List<ManagedProjectResponse> managed(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return operation.listManaged(currentUser);
    }

    @PutMapping("/managed/{id}/status")
    public ManagedProjectResponse setStatus(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id,
        @Valid @RequestBody ListingStatusRequest request,
        HttpServletRequest servletRequest
    ) {
        return operation.setListingStatus(currentUser, id, request, servletRequest.getRemoteAddr());
    }

    @GetMapping("/published")
    public List<PublishedProjectResponse> published(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return operation.listPublished(currentUser);
    }

    @PutMapping("/published/{id}/config")
    public PublishedProjectResponse saveConfig(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id,
        @Valid @RequestBody MapConfigRequest request,
        HttpServletRequest servletRequest
    ) {
        return operation.saveMapConfig(currentUser, id, request, servletRequest.getRemoteAddr());
    }

    @PutMapping(value = "/published/{id}/locations/{seq}/image", consumes = MediaType.APPLICATION_JSON_VALUE)
    public PublishedProjectResponse pickLocationImage(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id,
        @PathVariable int seq,
        @Valid @RequestBody LocationImageRequest request,
        HttpServletRequest servletRequest
    ) {
        return operation.pickLocationImage(currentUser, id, seq, request, servletRequest.getRemoteAddr());
    }

    @PutMapping(value = "/published/{id}/locations/{seq}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public PublishedProjectResponse uploadLocationImage(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id,
        @PathVariable int seq,
        @RequestPart("image") MultipartFile image,
        HttpServletRequest servletRequest
    ) {
        return operation.uploadLocationImage(currentUser, id, seq, image, servletRequest.getRemoteAddr());
    }

    @DeleteMapping("/published/{id}/locations/{seq}/image")
    public PublishedProjectResponse clearLocationImage(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id,
        @PathVariable int seq,
        HttpServletRequest servletRequest
    ) {
        return operation.clearLocationImage(currentUser, id, seq, servletRequest.getRemoteAddr());
    }
}
