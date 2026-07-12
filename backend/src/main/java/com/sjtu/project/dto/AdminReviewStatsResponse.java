package com.sjtu.project.dto;

// 对齐 frontend/shared/data/review.js 的 fetchReviewStats。
// flagged 属治理模块，暂返回 0。
public record AdminReviewStatsResponse(
    long pendingProjects,
    long pendingOutcomes,
    long reviewedTotal,
    long flagged
) {
}
