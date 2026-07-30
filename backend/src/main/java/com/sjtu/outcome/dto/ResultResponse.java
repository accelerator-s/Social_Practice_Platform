package com.sjtu.outcome.dto;

import com.sjtu.outcome.domain.Outcome;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

// 公开成果库视图，对齐 frontend/shared/data/schema.js 的 Result。
// date 取审核通过时间：成果对外的时间语义是「何时公开」。
public record ResultResponse(
    String id,
    String locationId,
    String type,
    String title,
    String thumbnail,
    String url,
    String description,
    String originalFileName,
    String mediaType,
    Long fileSize,
    String date
) {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    public static ResultResponse from(Outcome o) {
        return new ResultResponse(
            String.valueOf(o.getId()),
            String.valueOf(o.getProjectId()),
            o.getType().apiValue(),
            o.getTitle(),
            OutcomeMediaUrls.thumbnail(o),
            OutcomeMediaUrls.resource(o),
            o.getDescription(),
            o.getResourceOriginalName(),
            o.getResourceMediaType(),
            o.getResourceSize(),
            date(o.getReviewedAt())
        );
    }

    private static String date(Instant instant) {
        return instant == null ? null : LocalDate.ofInstant(instant, ZONE).toString();
    }
}
