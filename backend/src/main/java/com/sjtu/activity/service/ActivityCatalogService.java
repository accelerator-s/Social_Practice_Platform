package com.sjtu.activity.service;

import com.sjtu.activity.domain.Activity;
import com.sjtu.activity.domain.Registration;
import com.sjtu.activity.domain.RegistrationStatus;
import com.sjtu.activity.dto.ActivityResponse;
import com.sjtu.activity.dto.PublicMapActivityResponse;
import com.sjtu.activity.repository.ActivityRepository;
import com.sjtu.activity.repository.RegistrationRepository;
import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectListingStatus;
import com.sjtu.project.domain.ProjectReviewStatus;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.project.service.ProjectJson;
import com.sjtu.support.exception.BusinessException;
import java.util.ArrayList;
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
    private final ProjectJson projectJson;

    public ActivityCatalogService(
        ActivityRepository activities,
        RegistrationRepository registrations,
        ProjectRepository projects,
        ProjectJson projectJson
    ) {
        this.activities = activities;
        this.registrations = registrations;
        this.projects = projects;
        this.projectJson = projectJson;
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> listAll(Long userId) {
        List<Long> projectIds = publishedProjectIds();
        if (projectIds.isEmpty()) return List.of();
        return toResponses(
            activities.findByProjectIdInAndArchivedAtIsNullOrderByStartDateAsc(projectIds),
            userId
        );
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> listForProject(Long projectId, Long userId) {
        requirePublished(projectId);
        return toResponses(
            activities.findByProjectIdAndArchivedAtIsNullOrderByStartDateAsc(projectId),
            userId
        );
    }

    // 地图上的活动 = 已发布的报名活动 + 申报行程阶段，后者无名额与地点，仅参与计数与展示。
    @Transactional(readOnly = true)
    public List<PublicMapActivityResponse> listForPublicMap() {
        List<Project> published = projects.findByReviewStatusAndListingStatusOrderByReviewedAtDesc(
            ProjectReviewStatus.APPROVED, ProjectListingStatus.ONLINE);
        if (published.isEmpty()) return List.of();
        List<Long> projectIds = published.stream().map(Project::getId).toList();
        List<PublicMapActivityResponse> merged = new ArrayList<>();
        for (Activity activity
            : activities.findByProjectIdInAndArchivedAtIsNullOrderByStartDateAsc(projectIds)) {
            merged.add(PublicMapActivityResponse.from(activity));
        }
        for (Project project : published) {
            merged.addAll(schedulePhasesOf(project));
        }
        return merged;
    }

    private List<PublicMapActivityResponse> schedulePhasesOf(Project project) {
        List<Object> phases = projectJson.readObjectList(project.getScheduleJson());
        List<PublicMapActivityResponse> result = new ArrayList<>();
        for (int i = 0; i < phases.size(); i++) {
            if (!(phases.get(i) instanceof Map<?, ?> phase)) continue;
            String title = textOf(phase.get("phase"));
            String date = textOf(phase.get("date"));
            if (title == null && date == null) continue;
            result.add(new PublicMapActivityResponse(
                "s-" + project.getId() + "-" + i,
                String.valueOf(project.getId()),
                title,
                date,
                textOf(phase.get("endDate")),
                null,
                seqsOf(phase.get("locations"))
            ));
        }
        return result;
    }

    private static String textOf(Object value) {
        if (value == null) return null;
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }

    // 行程行内的地点下标数组，非法值过滤。
    private static List<Integer> seqsOf(Object value) {
        if (!(value instanceof List<?> raw)) return List.of();
        List<Integer> seqs = new ArrayList<>();
        for (Object item : raw) {
            if (item instanceof Number number && number.intValue() >= 0) {
                seqs.add(number.intValue());
            }
        }
        return seqs;
    }

    List<ActivityResponse> toResponses(List<Activity> list) {
        return toResponses(list, null);
    }

    List<ActivityResponse> toResponses(List<Activity> list, Long userId) {
        Map<Long, Long> enrolled = enrolledOf(list);
        Map<Long, String> registrationStatuses = registrationStatusesOf(list, userId);
        return list.stream()
            .map(a -> ActivityResponse.from(
                a,
                enrolled.getOrDefault(a.getId(), 0L),
                registrationStatuses.get(a.getId())
            ))
            .toList();
    }

    private Map<Long, String> registrationStatusesOf(List<Activity> list, Long userId) {
        if (list.isEmpty() || userId == null) return Map.of();
        List<Long> ids = list.stream().map(Activity::getId).toList();
        Map<Long, String> statuses = new HashMap<>();
        for (Registration registration
            : registrations.findByUserIdAndActivityIdInAndStatusIn(userId, ids, OCCUPYING)) {
            statuses.put(registration.getActivityId(), registration.getStatus().apiValue());
        }
        return statuses;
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
                HttpStatus.NOT_FOUND, "PROJECT_NOT_FOUND", "项目不存在"));
    }
}
