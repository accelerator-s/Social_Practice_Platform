package com.sjtu.project.dto;

import com.sjtu.project.domain.Project;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

// 审核台视图：展示项目申报材料，对齐 frontend/shared/data/seed/review.json。
public record AdminProjectReviewResponse(
    String id,
    String name,
    List<ProjectLocationDto> locations,
    int category,
    String categoryName,
    String owner,
    String school,
    String cover,
    String submittedAt,
    String status,
    String intro,
    String content,
    List<String> outcomesPlan,
    List<Object> schedule,
    String reviewNote
) {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    public static AdminProjectReviewResponse from(
        Project p,
        List<ProjectLocationDto> locations,
        String ownerName,
        String content,
        List<String> outcomesPlan,
        List<Object> schedule
    ) {
        return new AdminProjectReviewResponse(
            String.valueOf(p.getId()),
            p.getName(),
            locations,
            p.getCategory(),
            p.getCategoryName(),
            ownerName,
            p.getSchool(),
            p.getCover(),
            date(p.getSubmittedAt()),
            p.getReviewStatus().apiValue(),
            p.getSummary(),
            content,
            outcomesPlan,
            schedule,
            p.getReviewNote()
        );
    }

    private static String date(Instant instant) {
        return instant == null ? null : LocalDate.ofInstant(instant, ZONE).toString();
    }
}
