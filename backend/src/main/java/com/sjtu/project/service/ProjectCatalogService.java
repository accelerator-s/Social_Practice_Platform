package com.sjtu.project.service;

import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectListingStatus;
import com.sjtu.project.domain.ProjectReviewStatus;
import com.sjtu.project.dto.LocationResponse;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.support.exception.BusinessException;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 公开项目库与首页地图：
// - 项目库/详情：已发布（APPROVED）且在架（ONLINE）。
// - 首页地图：在项目库基础上再要求管理员策展上图（onHomepage），并套用展示覆盖。
@Service
public class ProjectCatalogService {

    private final ProjectRepository projects;
    private final ProjectJson json;
    private final ProjectImages images;
    private final ContentSanitizer sanitizer;

    public ProjectCatalogService(
        ProjectRepository projects,
        ProjectJson json,
        ProjectImages images,
        ContentSanitizer sanitizer
    ) {
        this.projects = projects;
        this.json = json;
        this.images = images;
        this.sanitizer = sanitizer;
    }

    @Transactional(readOnly = true)
    public List<LocationResponse> listPublished() {
        return projects.findByReviewStatusAndListingStatusOrderByReviewedAtDesc(
                ProjectReviewStatus.APPROVED, ProjectListingStatus.ONLINE)
            .stream()
            .map(this::toLocation)
            .toList();
    }

    @Transactional(readOnly = true)
    public LocationResponse getPublished(Long id) {
        Project project = projects
            .findByIdAndReviewStatusAndListingStatus(id, ProjectReviewStatus.APPROVED, ProjectListingStatus.ONLINE)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PROJECT_NOT_FOUND", "\u9879\u76ee\u4e0d\u5b58\u5728"));
        return toLocation(project);
    }

    @Transactional(readOnly = true)
    public List<LocationResponse> listHomepage() {
        return projects.findByReviewStatusAndListingStatusAndOnHomepageTrueOrderByReviewedAtDesc(
                ProjectReviewStatus.APPROVED, ProjectListingStatus.ONLINE)
            .stream()
            .map(this::toHomepageLocation)
            .toList();
    }

    private LocationResponse toLocation(Project project) {
        return LocationResponse.from(project, sanitizer.clean(json.readObjectList(project.getContentJson())));
    }

    private LocationResponse toHomepageLocation(Project project) {
        String name = firstNonBlank(project.getDisplayTitle(), project.getName());
        String summary = firstNonBlank(project.getDisplaySummary(), project.getSummary());
        String cover = firstNonBlank(
            images.srcOf(project.getContentJson(), project.getDisplayImageId()),
            project.getCover()
        );
        List<Object> content = project.getDisplayText() != null && !project.getDisplayText().isBlank()
            ? List.of(Map.of("type", "block-paragraph", "text", sanitizer.cleanText(project.getDisplayText())))
            : sanitizer.clean(json.readObjectList(project.getContentJson()));
        return LocationResponse.curated(project, content, name, summary, cover);
    }

    private static String firstNonBlank(String preferred, String fallback) {
        return preferred != null && !preferred.isBlank() ? preferred : fallback;
    }
}
