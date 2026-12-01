package com.sjtu.project.dto;

public record ProjectMemberResponse(
    Long membershipId,
    Long id,
    String name,
    String studentId,
    String email,
    String role,
    String status
) {
}
