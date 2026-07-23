package com.sjtu.superadmin.dto;

import com.sjtu.user.domain.User;
import java.time.Instant;
import java.time.LocalDate;

public record SuperadminUserDetailResponse(
    Long id,
    String name,
    String studentId,
    String email,
    String role,
    String status,
    boolean emailVerified,
    String phone,
    String college,
    String grade,
    String bio,
    LocalDate joinedAt,
    String statusReason,
    Instant statusChangedAt,
    Long statusChangedBy
) {
    public static SuperadminUserDetailResponse from(User user) {
        return new SuperadminUserDetailResponse(
            user.getId(),
            user.getName(),
            user.getStudentId(),
            user.getEmail(),
            user.getRole().apiValue(),
            user.getStatus().apiValue(),
            user.isEmailVerified(),
            user.getPhone(),
            user.getCollege(),
            user.getGradeLabel(),
            user.getBio(),
            user.getJoinedAt(),
            user.getStatusReason(),
            user.getStatusChangedAt(),
            user.getStatusChangedBy()
        );
    }
}
