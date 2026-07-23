package com.sjtu.activity.service;

import com.sjtu.activity.domain.Activity;
import com.sjtu.activity.domain.RegistrationStatus;
import com.sjtu.activity.dto.ActivityResponse;
import com.sjtu.activity.dto.PublicMapActivityResponse;
import com.sjtu.activity.repository.ActivityRepository;
import com.sjtu.activity.repository.RegistrationRepository;
import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectListingStatus;
import com.sjtu.project.domain.ProjectReviewStatus;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.support.exception.BusinessException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 公开活动目录：只暴露已发布（APPROVED 且 ONLINE）项目下的活动。
@Service
public class ActivityCatalogService {

    // 待审与已通过都占名额，驳回后名额释放。
    static final List<RegistrationStatus> OCCUPYING =
        List.of(RegistrationStatus.PENDING, RegistrationStatus.APPROVED);

    private final ActivityRepository activities;
    private final RegistrationRepository registrations;
    private final ProjectRepository projects;

    public ActivityCatalogService(
        ActivityRepository activities,
        RegistrationRepository registrations,
        ProjectRepository projects
    ) {
        this.activities = activities;
        this.registrations = registrations;
        this.projects = projects;
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> listAll() {
        List<Long> projectIds = publishedProjectIds();
        if (projectIds.isEmpty()) return List.of();
        return toResponses(activities.findByProjectIdInAndArchivedAtIsNullOrderByStartDateAsc(projectIds));
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> listForProject(Long projectId) {
        requirePublished(projectId);
        return toResponses(activities.findByProjectIdAndArchivedAtIsNullOrderByStartDateAsc(projectId));
    }

    @Transactional(readOnly = true)
    public List<PublicMapActivityResponse> listForPublicMap() {
        List<Long> projectIds = publishedProjectIds();
        if (projectIds.isEmpty()) return List.of();
        return activities.findByProjectIdInAndArchivedAtIsNullOrderByStartDateAsc(projectIds)
            .stream()
            .map(PublicMapActivityResponse::from)
            .toList();
    }

    List<ActivityResponse> toResponses(List<Activity> list) {
        Map<Long, Long> enrolled = enrolledOf(list);
        return list.stream()
            .map(a -> ActivityResponse.from(a, enrolled.getOrDefault(a.getId(), 0L)))
            .toList();
    }

    private Map<Long, Long> enrolledOf(List<Activity> list) {
        if (list.isEmpty()) return Map.of();
        List<Long> ids = list.stream().map(Activity::getId).toList();
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : registrations.countGroupedByActivity(ids, OCCUPYING)) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        return counts;
    }

    private List<Long> publishedProjectIds() {
        return projects.findByReviewStatusAndListingStatusOrderByReviewedAtDesc(
                ProjectReviewStatus.APPROVED, ProjectListingStatus.ONLINE)
            .stream()
            .map(Project::getId)
            .toList();
    }

    private void requirePublished(Long projectId) {
        projects.findByIdAndReviewStatusAndListingStatus(
                projectId, ProjectReviewStatus.APPROVED, ProjectListingStatus.ONLINE)
            .orElseThrow(() -> new BusinessException(
                HttpStatus.NOT_FOUND, "PROJECT_NOT_FOUND", "\u9879\u76ee\u4e0d\u5b58\u5728"));
    }
}
