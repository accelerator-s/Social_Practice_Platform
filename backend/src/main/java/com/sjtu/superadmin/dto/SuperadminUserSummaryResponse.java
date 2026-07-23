package com.sjtu.superadmin.dto;

import com.sjtu.user.domain.User;
import java.time.LocalDate;

public record SuperadminUserSummaryResponse(
    Long id,
    String name,
    String studentId,
    String email,
    String role,
    String status,
    boolean emailVerified,
    LocalDate joinedAt
) {
    public static SuperadminUserSummaryResponse from(User user) {
        return new SuperadminUserSummaryResponse(
            user.getId(),
            user.getName(),
            user.getStudentId(),
            user.getEmail(),
            user.getRole().apiValue(),
            user.getStatus().apiValue(),
            user.isEmailVerified(),
            user.getJoinedAt()
        );
    }
}
