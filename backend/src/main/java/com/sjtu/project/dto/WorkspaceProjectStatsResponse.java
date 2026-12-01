package com.sjtu.project.dto;

// 对齐 frontend/shared/data/my-projects.js 的 fetchMyProjectStats。
public record WorkspaceProjectStatsResponse(
    long projectCount,
    long ongoingCount,
    long pendingApplications,
    long pendingMembershipApplications,
    long pendingOutcomes
) {
}
