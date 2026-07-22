package com.sjtu.project.dto;

import com.sjtu.activity.dto.ApplicationResponse;
import com.sjtu.outcome.dto.WorkspaceOutcomeResponse;
import com.sjtu.project.domain.Project;
import java.util.List;

public record WorkspaceProjectResponse(
    String id,
    String name,
    String province,
    List<Double> centroid,
    int category,
    String status,
    String reviewStatus,
    String memberRole,
    boolean memberRecruitmentEnabled,
    String summary,
    List<Object> schedule,
    List<ProjectMemberResponse> members,
    List<ApplicationResponse> applications,
    List<WorkspaceOutcomeResponse> outcomes
) {
    public static WorkspaceProjectResponse from(
        Project project,
        String memberRole,
        List<Object> schedule,
        List<ProjectMemberResponse> members,
        List<ApplicationResponse> applications,
        List<WorkspaceOutcomeResponse> outcomes
    ) {
        return new WorkspaceProjectResponse(
            String.valueOf(project.getId()),
            project.getName(),
            project.getProvince(),
            centroid(project),
            project.getCategory(),
            project.getStage().apiValue(),
            project.getReviewStatus().apiValue(),
            memberRole,
            project.isMemberRecruitmentEnabled(),
            project.getSummary(),
            schedule,
            members,
            applications,
            outcomes
        );
    }

    private static List<Double> centroid(Project project) {
        if (project.getCentroidLng() == null || project.getCentroidLat() == null) return null;
        return List.of(project.getCentroidLng(), project.getCentroidLat());
    }
}
