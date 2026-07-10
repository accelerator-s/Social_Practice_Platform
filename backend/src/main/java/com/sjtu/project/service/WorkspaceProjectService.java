package com.sjtu.project.service;

import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectReviewStatus;
import com.sjtu.project.domain.ProjectStage;
import com.sjtu.project.dto.ProjectSaveRequest;
import com.sjtu.project.dto.WorkspaceProjectResponse;
import com.sjtu.project.dto.WorkspaceProjectStatsResponse;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 我的项目工作台：本人项目的读写与送审。
@Service
public class WorkspaceProjectService {

    private final ProjectRepository projects;
    private final ProjectJson json;
    private final PermissionService permissions;

    public WorkspaceProjectService(ProjectRepository projects, ProjectJson json, PermissionService permissions) {
        this.projects = projects;
        this.json = json;
        this.permissions = permissions;
    }

    @Transactional(readOnly = true)
    public List<WorkspaceProjectResponse> listMine(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_READ_OWN);
        return projects.findByOwnerIdOrderByCreatedAtDesc(currentUser.id())
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public WorkspaceProjectStatsResponse stats(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_READ_OWN);
        List<Project> mine = projects.findByOwnerIdOrderByCreatedAtDesc(currentUser.id());
        long ongoing = mine.stream().filter(p -> p.getStage() == ProjectStage.ONGOING).count();
        return new WorkspaceProjectStatsResponse(mine.size(), ongoing, 0, 0);
    }

    @Transactional(readOnly = true)
    public WorkspaceProjectResponse getMine(AuthenticatedUser currentUser, Long id) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_READ_OWN);
        return toResponse(loadOwned(currentUser, id));
    }

    @Transactional
    public WorkspaceProjectResponse create(AuthenticatedUser currentUser, ProjectSaveRequest request) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_CREATE);
        Project project = new Project();
        project.setOwnerId(currentUser.id());
        project.setReviewStatus(ProjectReviewStatus.DRAFT);
        project.setStage(ProjectStage.ONGOING);
        applyRequest(project, request);
        return toResponse(projects.save(project));
    }

    @Transactional
    public WorkspaceProjectResponse update(AuthenticatedUser currentUser, Long id, ProjectSaveRequest request) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_UPDATE_OWN);
        Project project = loadOwned(currentUser, id);
        if (project.getReviewStatus() == ProjectReviewStatus.SUBMITTED) {
            throw new BusinessException(HttpStatus.CONFLICT, "PROJECT_UNDER_REVIEW", "\u9879\u76ee\u5ba1\u6838\u4e2d\uff0c\u4e0d\u53ef\u7f16\u8f91");
        }
        if (project.getReviewStatus() == ProjectReviewStatus.APPROVED) {
            throw new BusinessException(HttpStatus.CONFLICT, "PROJECT_PUBLISHED", "\u9879\u76ee\u5df2\u53d1\u5e03\uff0c\u4e0d\u53ef\u76f4\u63a5\u7f16\u8f91");
        }
        applyRequest(project, request);
        return toResponse(projects.save(project));
    }

    @Transactional
    public WorkspaceProjectResponse submit(AuthenticatedUser currentUser, Long id) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_SUBMIT);
        Project project = loadOwned(currentUser, id);
        if (project.getReviewStatus() != ProjectReviewStatus.DRAFT
            && project.getReviewStatus() != ProjectReviewStatus.REJECTED) {
            throw new BusinessException(HttpStatus.CONFLICT, "PROJECT_NOT_SUBMITTABLE", "\u5f53\u524d\u72b6\u6001\u4e0d\u53ef\u63d0\u4ea4\u5ba1\u6838");
        }
        project.setReviewStatus(ProjectReviewStatus.SUBMITTED);
        project.setSubmittedAt(Instant.now());
        project.setReviewedAt(null);
        project.setReviewerId(null);
        project.setReviewNote(null);
        return toResponse(projects.save(project));
    }

    private Project loadOwned(AuthenticatedUser currentUser, Long id) {
        return projects.findByIdAndOwnerId(id, currentUser.id())
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PROJECT_NOT_FOUND", "\u9879\u76ee\u4e0d\u5b58\u5728"));
    }

    private void applyRequest(Project project, ProjectSaveRequest request) {
        project.setName(request.name());
        project.setSummary(request.summary());
        project.setProvince(request.province());
        project.setAdcode(request.adcode());
        project.setCity(request.city());
        project.setCityAdcode(request.cityAdcode());
        applyCentroid(project, request.centroid());
        project.setCategory(request.category() == null ? 0 : request.category());
        project.setPencilColor(request.pencilColor());
        project.setPaperColor(request.paperColor());
        project.setCameraRotationY(request.cameraRotationY());
        project.setCameraRotationX(request.cameraRotationX());
        project.setCameraElevation(request.cameraElevation());
        project.setCover(request.cover());
        project.setContentJson(json.write(request.content()));
        project.setSchool(request.school());
        project.setMembersJson(json.write(request.members()));
        project.setScheduleJson(json.write(request.schedule()));
        project.setOutcomesPlanJson(json.write(request.outcomesPlan()));
        project.setHasRegistration(Boolean.TRUE.equals(request.hasRegistration()));
        project.setHasResults(Boolean.TRUE.equals(request.hasResults()));
    }

    private void applyCentroid(Project project, List<Double> centroid) {
        if (centroid == null || centroid.size() < 2) {
            project.setCentroidLng(null);
            project.setCentroidLat(null);
            return;
        }
        project.setCentroidLng(centroid.get(0));
        project.setCentroidLat(centroid.get(1));
    }

    private WorkspaceProjectResponse toResponse(Project project) {
        return WorkspaceProjectResponse.from(
            project,
            json.readObjectList(project.getScheduleJson()),
            json.readObjectList(project.getMembersJson())
        );
    }
}
