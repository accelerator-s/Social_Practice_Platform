package com.sjtu.outcome.dto;

import com.sjtu.outcome.domain.Outcome;

// 我的项目页的成果条目，对齐 frontend/shared/data/seed/my-projects.json 的 outcomes。
public record WorkspaceOutcomeResponse(
    String id,
    int revision,
    String submitterId,
    String submittedAt,
    String title,
    String type,
    String url,
    String cover,
    String description,
    OutcomeCategoryResponse category,
    String content,
    String documentText,
    String originalFileName,
    String mediaType,
    Long fileSize,
    String status,
    String reviewNote,
    boolean canResubmit
) {
    public static WorkspaceOutcomeResponse from(Outcome o, Long currentUserId) {
        return new WorkspaceOutcomeResponse(
            String.valueOf(o.getId()),
            o.getRevision(),
            String.valueOf(o.getSubmitterId()),
            o.getSubmittedAt().toString(),
            o.getTitle(),
            o.getType().apiValue(),
            OutcomeMediaUrls.resource(o),
            OutcomeMediaUrls.thumbnail(o),
            o.getDescription(),
            OutcomeCategoryResponse.from(o.getCategory()),
            o.getContent(),
            o.getDocumentText(),
            o.getResourceOriginalName(),
            o.getResourceMediaType(),
            o.getResourceSize(),
            o.getReviewStatus().apiValue(),
            o.getReviewNote(),
            o.getReviewStatus() == com.sjtu.outcome.domain.OutcomeReviewStatus.REJECTED
                && o.getSubmitterId().equals(currentUserId)
        );
    }
}
