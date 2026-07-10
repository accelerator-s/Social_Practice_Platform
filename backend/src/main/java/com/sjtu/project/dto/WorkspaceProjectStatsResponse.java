package com.sjtu.project.dto;

// 对齐 frontend/shared/data/my-projects.js 的 fetchMyProjectStats。
// pendingApplications / pendingOutcomes 属报名、成果模块，暂返回 0。
public record WorkspaceProjectStatsResponse(
    long projectCount,
    long ongoingCount,
    long pendingApplications,
    long pendingOutcomes
) {
}
