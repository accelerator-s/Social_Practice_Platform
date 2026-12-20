package com.sjtu.outcome.dto;

import com.sjtu.outcome.domain.Outcome;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

// 成果审核台视图，对齐 frontend/shared/data/seed/review.json 的 outcomeReviews。
public record AdminOutcomeReviewResponse(
    String id,
    int revision,
    String title,
    String type,
    String project,
    String submittedBy,
    String submittedAt,
    String status,
    String cover,
    String description,
    OutcomeCategoryResponse category,
    String content,
    String documentText,
    String sourceUrl,
    String originalFileName,
    String mediaType,
    Long fileSize,
    String reviewNote
) {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    public static AdminOutcomeReviewResponse from(Outcome o, String projectName, String submitterName) {
        return new AdminOutcomeReviewResponse(
            String.valueOf(o.getId()),
            o.getRevision(),
            o.getTitle(),
            o.getType().apiValue(),
            projectName,
            submitterName,
            date(o.getSubmittedAt()),
            o.getReviewStatus().apiValue(),
            OutcomeMediaUrls.thumbnail(o),
            o.getDescription(),
            OutcomeCategoryResponse.from(o.getCategory()),
            o.getContent(),
            o.getDocumentText(),
            OutcomeMediaUrls.resource(o),
            o.getResourceOriginalName(),
            o.getResourceMediaType(),
            o.getResourceSize(),
            o.getReviewNote()
        );
    }

    private static String date(Instant instant) {
        return instant == null ? null : LocalDate.ofInstant(instant, ZONE).toString();
    }
}
