package com.sjtu.project.dto;

// 对齐 frontend/shared/data/review.js 的 fetchReviewStats。
// flagged 取治理模块的活跃标记数。
public record AdminReviewStatsResponse(
    long pendingProjects,
    long pendingOutcomes,
    long reviewedTotal,
    long flagged
) {
}
