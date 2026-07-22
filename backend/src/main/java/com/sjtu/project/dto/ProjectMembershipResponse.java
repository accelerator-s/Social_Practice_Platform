package com.sjtu.project.dto;

public record ProjectMembershipResponse(
    Long id,
    String projectId,
    String projectName,
    Long userId,
    String userName,
    String email,
    String studentId,
    String requestType,
    String status,
    String note,
    String requestedAt
) {
}
