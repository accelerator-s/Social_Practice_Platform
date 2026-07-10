package com.sjtu.project.dto;

// 对齐 frontend/shared/data/review.js 的 fetchReviewStats。
// pendingOutcomes / flagged 属成果、治理模块，暂返回 0。
public record AdminReviewStatsResponse(
    long pendingProjects,
    long pendingOutcomes,
    long reviewedTotal,
    long flagged
) {
}
