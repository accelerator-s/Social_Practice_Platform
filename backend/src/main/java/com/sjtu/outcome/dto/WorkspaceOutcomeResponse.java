package com.sjtu.outcome.dto;

import com.sjtu.outcome.domain.Outcome;

// 我的项目页的成果条目，对齐 frontend/shared/data/seed/my-projects.json 的 outcomes。
public record WorkspaceOutcomeResponse(
    String id,
    String title,
    String type,
    String status
) {
    public static WorkspaceOutcomeResponse from(Outcome o) {
        return new WorkspaceOutcomeResponse(
            String.valueOf(o.getId()),
            o.getTitle(),
            o.getType().apiValue(),
            o.getReviewStatus().apiValue()
        );
    }
}
