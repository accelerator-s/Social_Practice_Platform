package com.sjtu.activity.dto;

import com.sjtu.activity.domain.Registration;

// 报名申请视图，对齐 frontend/shared/data/seed/my-projects.json 的 applications。
public record ApplicationResponse(
    String id,
    String name,
    String studentId,
    String note,
    String status
) {
    public static ApplicationResponse from(Registration r) {
        return new ApplicationResponse(
            String.valueOf(r.getId()),
            r.getName(),
            r.getStudentId(),
            r.getNote(),
            r.getStatus().apiValue()
        );
    }
}
