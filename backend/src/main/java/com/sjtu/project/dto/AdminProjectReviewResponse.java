package com.sjtu.project.dto;

import com.sjtu.project.domain.Project;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

// 审核台视图，对齐 frontend/shared/data/seed/review.json。
public record AdminProjectReviewResponse(
    String id,
    String name,
    String province,
    int category,
    String owner,
    String school,
    String submittedAt,
    String status,
    String intro,
    List<Object> members,
    List<String> outcomesPlan,
    List<Object> schedule,
    String reviewNote
) {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    public static AdminProjectReviewResponse from(
        Project p,
        String ownerName,
        List<Object> members,
        List<String> outcomesPlan,
        List<Object> schedule
    ) {
        return new AdminProjectReviewResponse(
            String.valueOf(p.getId()),
            p.getName(),
            p.getProvince(),
            p.getCategory(),
            ownerName,
            p.getSchool(),
            date(p.getSubmittedAt()),
            p.getReviewStatus().apiValue(),
            p.getSummary(),
            members,
            outcomesPlan,
            schedule,
            p.getReviewNote()
        );
    }

    private static String date(Instant instant) {
        return instant == null ? null : LocalDate.ofInstant(instant, ZONE).toString();
    }
}
