package com.sjtu.outcome.dto;

// 审核记录条目，对齐 frontend/shared/data/seed/review.json 的 records。
// id 带 p- / o- 前缀区分项目与成果来源，避免两表主键撞号。
public record ReviewRecordResponse(
    String id,
    String kind,
    String target,
    String action,
    String reviewer,
    String at,
    String note
) {
}
