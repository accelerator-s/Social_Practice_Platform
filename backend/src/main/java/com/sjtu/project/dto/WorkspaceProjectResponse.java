package com.sjtu.project.dto;

import com.sjtu.activity.dto.ApplicationResponse;
import com.sjtu.outcome.dto.WorkspaceOutcomeResponse;
import com.sjtu.project.domain.Project;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

// 工作台项目视图：申报材料全量回显 + 运营数据（成员 / 报名 / 实际成果）。
public record WorkspaceProjectResponse(
    String id,
    String name,
    String province,
    Integer adcode,
    String city,
    Integer cityAdcode,
    List<Double> centroid,
    int category,
    String categoryName,
    String school,
    String cover,
    String status,
    String listingStatus,
    String reviewStatus,
    String reviewNote,
    String submittedAt,
    String memberRole,
    boolean memberRecruitmentEnabled,
    int memberLimit,
    int pendingMembershipApplications,
    String summary,
    String content,
    List<Object> schedule,
    List<String> outcomesPlan,
    List<ProjectMemberResponse> members,
    List<ApplicationResponse> applications,
    List<WorkspaceOutcomeResponse> outcomes
) {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    public static WorkspaceProjectResponse from(
        Project project,
        String memberRole,
        String content,
        List<Object> schedule,
        List<String> outcomesPlan,
        List<ProjectMemberResponse> members,
        int pendingMembershipApplications,
        List<ApplicationResponse> applications,
        List<WorkspaceOutcomeResponse> outcomes
    ) {
        return new WorkspaceProjectResponse(
            String.valueOf(project.getId()),
            project.getName(),
            project.getProvince(),
            project.getAdcode(),
            project.getCity(),
            project.getCityAdcode(),
            centroid(project),
            project.getCategory(),
            project.getCategoryName(),
            project.getSchool(),
            project.getCover(),
            project.getStage().apiValue(),
            project.getListingStatus().apiValue(),
            project.getReviewStatus().apiValue(),
            project.getReviewNote(),
            date(project.getSubmittedAt()),
            memberRole,
            project.isMemberRecruitmentEnabled(),
            project.getMemberLimit(),
            pendingMembershipApplications,
            project.getSummary(),
            content,
            schedule,
            outcomesPlan,
            members,
            applications,
            outcomes
        );
    }

    private static List<Double> centroid(Project project) {
        if (project.getCentroidLng() == null || project.getCentroidLat() == null) return null;
        return List.of(project.getCentroidLng(), project.getCentroidLat());
    }

    private static String date(Instant instant) {
        return instant == null ? null : LocalDate.ofInstant(instant, ZONE).toString();
    }
}
