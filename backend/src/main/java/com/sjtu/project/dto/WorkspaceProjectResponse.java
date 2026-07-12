package com.sjtu.project.dto;

import com.sjtu.activity.dto.ApplicationResponse;
import com.sjtu.outcome.dto.WorkspaceOutcomeResponse;
import com.sjtu.project.domain.Project;
import java.util.List;

// 我的项目工作台视图，对齐 frontend/shared/data/seed/my-projects.json。
public record WorkspaceProjectResponse(
    String id,
    String name,
    String province,
    List<Double> centroid,
    int category,
    String status,
    String reviewStatus,
    String memberRole,
    String summary,
    List<Object> schedule,
    List<Object> members,
    List<ApplicationResponse> applications,
    List<WorkspaceOutcomeResponse> outcomes
) {
    public static WorkspaceProjectResponse from(
        Project p,
        List<Object> schedule,
        List<Object> members,
        List<ApplicationResponse> applications,
        List<WorkspaceOutcomeResponse> outcomes
    ) {
        return new WorkspaceProjectResponse(
            String.valueOf(p.getId()),
            p.getName(),
            p.getProvince(),
            centroid(p),
            p.getCategory(),
            p.getStage().apiValue(),
            p.getReviewStatus().apiValue(),
            "owner",
            p.getSummary(),
            schedule,
            members,
            applications,
            outcomes
        );
    }

    private static List<Double> centroid(Project p) {
        if (p.getCentroidLng() == null || p.getCentroidLat() == null) return null;
        return List.of(p.getCentroidLng(), p.getCentroidLat());
    }
}
