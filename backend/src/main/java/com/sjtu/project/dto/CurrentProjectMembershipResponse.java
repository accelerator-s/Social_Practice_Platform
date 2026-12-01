package com.sjtu.project.dto;

public record CurrentProjectMembershipResponse(
    String status,
    String requestType,
    boolean canApply
) {
}
