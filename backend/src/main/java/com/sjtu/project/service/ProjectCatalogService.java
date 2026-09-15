package com.sjtu.project.service;

import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectListingStatus;
import com.sjtu.project.domain.ProjectLocation;
import com.sjtu.project.domain.ProjectReviewStatus;
import com.sjtu.project.dto.LocationResponse;
import com.sjtu.project.dto.ProjectLocationDto;
import com.sjtu.project.repository.ProjectLocationRepository;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.support.exception.BusinessException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 公开项目库与首页地图：
// - 项目库/详情：已发布（APPROVED）且在架（ONLINE）。
// - 首页地图：在项目库基础上再要求管理员策展上图（onHomepage），并套用展示覆盖。
// 正文为 Markdown 原文输出，渲染与转义由前端负责。
@Service
public class ProjectCatalogService {

    private final ProjectRepository projects;
    private final ProjectLocationRepository locations;
    private final ProjectImages images;

    public ProjectCatalogService(
        ProjectRepository projects,
        ProjectLocationRepository locations,
        ProjectImages images
    ) {
        this.projects = projects;
        this.locations = locations;
        this.images = images;
    }

    @Transactional(readOnly = true)
    public List<LocationResponse> listPublished() {
        List<Project> list = projects.findByReviewStatusAndListingStatusOrderByReviewedAtDesc(
            ProjectReviewStatus.APPROVED, ProjectListingStatus.ONLINE);
        Map<Long, List<ProjectLocationDto>> locationsByProject = locationsFor(list);
        return list.stream()
            .map(project -> toLocation(project, locationsByProject.getOrDefault(project.getId(), List.of())))
            .toList();
    }

    @Transactional(readOnly = true)
    public LocationResponse getPublished(Long id) {
        Project project = projects
            .findByIdAndReviewStatusAndListingStatus(id, ProjectReviewStatus.APPROVED, ProjectListingStatus.ONLINE)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PROJECT_NOT_FOUND", "项目不存在"));
        return toLocation(project, ProjectLocationDto.list(locations.findByProjectIdOrderBySeqAsc(project.getId())));
    }

    @Transactional(readOnly = true)
    public List<LocationResponse> listHomepage() {
        List<Project> list = projects.findByReviewStatusAndListingStatusAndOnHomepageTrueOrderByReviewedAtDesc(
            ProjectReviewStatus.APPROVED, ProjectListingStatus.ONLINE);
        Map<Long, List<ProjectLocationDto>> locationsByProject = locationsFor(list);
        return list.stream()
            .map(project -> toHomepageLocation(project, locationsByProject.getOrDefault(project.getId(), List.of())))
            .toList();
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

    private LocationResponse toLocation(Project project, List<ProjectLocationDto> projectLocations) {
        return LocationResponse.from(project, projectLocations, nullToEmpty(project.getContentMarkdown()));
    }

    private LocationResponse toHomepageLocation(Project project, List<ProjectLocationDto> projectLocations) {
        String name = firstNonBlank(project.getDisplayTitle(), project.getName());
        String summary = firstNonBlank(project.getDisplaySummary(), project.getSummary());
        String cover = firstNonBlank(
            images.srcOf(project, project.getDisplayImageId()),
            project.getCover()
        );
        String content = firstNonBlank(
            project.getDisplayText(),
            nullToEmpty(project.getContentMarkdown())
        );
        return LocationResponse.curated(project, projectLocations, content, name, summary, cover);
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String firstNonBlank(String preferred, String fallback) {
        return preferred != null && !preferred.isBlank() ? preferred : fallback;
    }
}
