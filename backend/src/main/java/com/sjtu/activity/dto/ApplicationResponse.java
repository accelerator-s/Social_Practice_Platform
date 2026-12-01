package com.sjtu.activity.dto;

import com.sjtu.activity.domain.Registration;

// 报名申请视图，对齐 frontend/shared/data/seed/my-projects.json 的 applications。
public record ApplicationResponse(
    String id,
    String activityId,
    String activityTitle,
    String name,
    String studentId,
    String contact,
    String note,
    String status,
    String requestedAt
) {
    public static ApplicationResponse from(Registration r, String activityTitle) {
        return new ApplicationResponse(
            String.valueOf(r.getId()),
            String.valueOf(r.getActivityId()),
            activityTitle,
            r.getName(),
            r.getStudentId(),
            r.getContact(),
            r.getNote(),
            r.getStatus().apiValue(),
            r.getCreatedAt() == null ? null : r.getCreatedAt().toString()
        );
    }
}
