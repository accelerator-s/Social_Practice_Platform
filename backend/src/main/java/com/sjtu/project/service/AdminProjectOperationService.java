package com.sjtu.project.service;

import com.sjtu.notification.domain.NotificationType;
import com.sjtu.notification.service.NotificationService;
import com.sjtu.notification.service.NotificationTemplates;
import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectListingStatus;
import com.sjtu.project.domain.ProjectLocation;
import com.sjtu.project.domain.ProjectReviewStatus;
import com.sjtu.project.dto.ListingStatusRequest;
import com.sjtu.project.dto.LocationImageRequest;
import com.sjtu.project.dto.ManagedProjectResponse;
import com.sjtu.project.dto.MapConfigRequest;
import com.sjtu.project.dto.ProjectDisplayConfig;
import com.sjtu.project.dto.ProjectLocationDto;
import com.sjtu.project.dto.PublishedProjectResponse;
import com.sjtu.project.repository.ProjectLocationRepository;
import com.sjtu.project.repository.ProjectMembershipRepository;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.superadmin.service.AuditLogService;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import com.sjtu.user.domain.User;
import com.sjtu.user.repository.UserRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

// 平台运营：项目管理（上下架）与首页地图配置（策展上图 + 展示覆盖）。
// 两块都作用于已发布（APPROVED）项目，权限统一走 project:manage。
@Service
public class AdminProjectOperationService {

    private final ProjectRepository projects;
    private final ProjectLocationRepository locations;
    private final ProjectMembershipRepository memberships;
    private final UserRepository users;
    private final ProjectImages images;
    private final LocationImageStorageService locationImages;
    private final PermissionService permissions;
    private final AuditLogService audit;
    private final NotificationService notifications;

    public AdminProjectOperationService(
        ProjectRepository projects,
        ProjectLocationRepository locations,
        ProjectMembershipRepository memberships,
        UserRepository users,
        ProjectImages images,
        LocationImageStorageService locationImages,
        PermissionService permissions,
        AuditLogService audit,
        NotificationService notifications
    ) {
        this.projects = projects;
        this.locations = locations;
        this.memberships = memberships;
        this.users = users;
        this.images = images;
        this.locationImages = locationImages;
        this.permissions = permissions;
        this.audit = audit;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public List<ManagedProjectResponse> listManaged(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_MANAGE);
        List<Project> list = projects.findByReviewStatusOrderByReviewedAtDesc(ProjectReviewStatus.APPROVED);
        Map<Long, String> names = ownerNames(list);
        Map<Long, List<ProjectLocationDto>> locationsByProject = locationsFor(list);
        return list.stream()
            .map(p -> ManagedProjectResponse.from(
                p,
                locationsByProject.getOrDefault(p.getId(), List.of()),
                names.get(p.getOwnerId())
            ))
            .toList();
    }

    @Transactional
    public ManagedProjectResponse setListingStatus(
        AuthenticatedUser currentUser,
        Long id,
        ListingStatusRequest request,
        String ip
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_MANAGE);
        ProjectListingStatus status = ProjectListingStatus.fromApiValue(request.status());
        Project project = loadPublishedForUpdate(id);
        if (project.getListingStatus() == status) {
            return ManagedProjectResponse.from(project, locationsOf(project), ownerName(project.getOwnerId()));
        }
        project.setListingStatus(status);
        Project saved = projects.save(project);
        notifyParticipants(saved, status);
        audit.record(
            currentUser.id(),
            currentUser.user().getName(),
            status == ProjectListingStatus.ONLINE ? "project.online" : "project.offline",
            "project",
            String.valueOf(saved.getId()),
            saved.getName(),
            ip
        );
        return ManagedProjectResponse.from(saved, locationsOf(saved), ownerName(saved.getOwnerId()));
    }

    @Transactional(readOnly = true)
    public List<PublishedProjectResponse> listPublished(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_MANAGE);
        List<Project> list = projects.findByReviewStatusOrderByReviewedAtDesc(ProjectReviewStatus.APPROVED);
        Map<Long, String> names = ownerNames(list);
        Map<Long, List<ProjectLocationDto>> locationsByProject = locationsFor(list);
        return list.stream()
            .map(p -> toPublished(p, locationsByProject.getOrDefault(p.getId(), List.of()), names.get(p.getOwnerId())))
            .toList();
    }

    @Transactional
    public PublishedProjectResponse saveMapConfig(
        AuthenticatedUser currentUser,
        Long id,
        MapConfigRequest request,
        String ip
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_MANAGE);
        Project project = loadPublished(id);
        project.setOnHomepage(request.onHomepage());
        ProjectDisplayConfig display = request.display();
        project.setDisplayTitle(display == null ? null : blankToNull(display.title()));
        project.setDisplaySummary(display == null ? null : blankToNull(display.summary()));
        project.setDisplayText(display == null ? null : blankToNull(display.text()));
        project.setDisplayImageId(display == null ? null : blankToNull(display.imageId()));
        Project saved = projects.save(project);
        audit.record(
            currentUser.id(),
            currentUser.user().getName(),
            "project.map-config",
            "project",
            String.valueOf(saved.getId()),
            saved.getName(),
            ip
        );
        return toPublished(saved, locationsOf(saved), ownerName(saved.getOwnerId()));
    }

    // 挑图：从项目图池选一张作为地点展示图，存 src 串。
    @Transactional
    public PublishedProjectResponse pickLocationImage(
        AuthenticatedUser currentUser,
        Long id,
        int seq,
        LocationImageRequest request,
        String ip
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_MANAGE);
        Project project = loadPublished(id);
        ProjectLocation location = loadLocation(id, seq);
        String src = images.srcOf(project, request.imageId());
        if (src == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "IMAGE_NOT_FOUND", "图片不存在");
        }
        return applyLocationImage(currentUser, project, location, src, ip);
    }

    @Transactional
    public PublishedProjectResponse uploadLocationImage(
        AuthenticatedUser currentUser,
        Long id,
        int seq,
        MultipartFile file,
        String ip
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_MANAGE);
        Project project = loadPublished(id);
        ProjectLocation location = loadLocation(id, seq);
        String url = locationImages.store(id, seq, file);
        return applyLocationImage(currentUser, project, location, url, ip);
    }

    @Transactional
    public PublishedProjectResponse clearLocationImage(
        AuthenticatedUser currentUser,
        Long id,
        int seq,
        String ip
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_MANAGE);
        Project project = loadPublished(id);
        ProjectLocation location = loadLocation(id, seq);
        return applyLocationImage(currentUser, project, location, null, ip);
    }

    // 替换或清除时顺带删掉旧的上传文件；挑选的项目图前缀不匹配会被跳过。
    private PublishedProjectResponse applyLocationImage(
        AuthenticatedUser currentUser,
        Project project,
        ProjectLocation location,
        String image,
        String ip
    ) {
        locationImages.delete(location.getImage());
        location.setImage(image);
        locations.save(location);
        audit.record(
            currentUser.id(),
            currentUser.user().getName(),
            "project.location-image",
            "project",
            String.valueOf(project.getId()),
            project.getName(),
            ip
        );
        return toPublished(project, locationsOf(project), ownerName(project.getOwnerId()));
    }

    private ProjectLocation loadLocation(Long projectId, int seq) {
        return locations.findByProjectIdAndSeq(projectId, seq)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "LOCATION_NOT_FOUND", "地点不存在"));
    }

    private Project loadPublished(Long id) {
        Project project = projects.findById(id)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PROJECT_NOT_FOUND", "项目不存在"));
        if (project.getReviewStatus() != ProjectReviewStatus.APPROVED) {
            throw new BusinessException(HttpStatus.CONFLICT, "PROJECT_NOT_PUBLISHED", "项目尚未发布");
        }
        return project;
    }

    private Project loadPublishedForUpdate(Long id) {
        Project project = projects.findByIdForUpdate(id)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PROJECT_NOT_FOUND", "项目不存在"));
        if (project.getReviewStatus() != ProjectReviewStatus.APPROVED) {
            throw new BusinessException(HttpStatus.CONFLICT, "PROJECT_NOT_PUBLISHED", "项目尚未发布");
        }
        return project;
    }

    private void notifyParticipants(Project project, ProjectListingStatus status) {
        Set<Long> recipientIds = new LinkedHashSet<>();
        recipientIds.add(project.getOwnerId());
        memberships.findByProjectIdAndStatusInOrderByCreatedAtAsc(
                project.getId(), ProjectAccessService.PARTICIPATING)
            .forEach(membership -> recipientIds.add(membership.getUserId()));

        String template = status == ProjectListingStatus.ONLINE
            ? NotificationTemplates.PROJECT_LISTING_ONLINE
            : NotificationTemplates.PROJECT_LISTING_OFFLINE;
        String eventId = UUID.randomUUID().toString();
        for (Long recipientId : recipientIds) {
            notifications.create(
                recipientId,
                NotificationType.PROJECT,
                template,
                Map.of("projectName", project.getName()),
                "project",
                project.getId(),
                "project-listing:" + eventId + ":" + recipientId
            );
        }
    }

    // 展示编辑器的正文预填直接给整段 Markdown 原文，管理员在原文上删改。
    private PublishedProjectResponse toPublished(
        Project project,
        List<ProjectLocationDto> projectLocations,
        String ownerName
    ) {
        return PublishedProjectResponse.from(
            project,
            projectLocations,
            ownerName,
            project.getContentMarkdown(),
            images.list(project)
        );
    }

    private List<ProjectLocationDto> locationsOf(Project project) {
        return ProjectLocationDto.list(locations.findByProjectIdOrderBySeqAsc(project.getId()));
    }

    private Map<Long, List<ProjectLocationDto>> locationsFor(List<Project> list) {
        if (list.isEmpty()) return Map.of();
        List<Long> ids = list.stream().map(Project::getId).toList();
        return locations.findByProjectIdInOrderByProjectIdAscSeqAsc(ids).stream()
            .collect(Collectors.groupingBy(
                ProjectLocation::getProjectId,
                Collectors.mapping(ProjectLocationDto::from, Collectors.toList())
            ));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private String ownerName(Long ownerId) {
        return users.findById(ownerId).map(User::getName).orElse(null);
    }

    private Map<Long, String> ownerNames(List<Project> list) {
        List<Long> ownerIds = list.stream().map(Project::getOwnerId).distinct().toList();
        return users.findAllById(ownerIds).stream()
            .collect(Collectors.toMap(User::getId, User::getName, (a, b) -> a));
    }
}
