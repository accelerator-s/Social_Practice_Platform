package com.sjtu.user.dto;

import com.sjtu.user.domain.User;
import java.time.LocalDate;

public record UserResponse(
    Long id,
    String name,
    String studentId,
    String email,
    String role,
    String status,
    boolean emailVerified,
    String avatarColor,
    String bio,
    LocalDate joinedAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
            user.getId(),
            user.getName(),
            user.getStudentId(),
            user.getEmail(),
            user.getRole().apiValue(),
            user.getStatus().apiValue(),
            user.isEmailVerified(),
            user.getAvatarColor(),
            user.getBio(),
            user.getJoinedAt()
        );
    }
}