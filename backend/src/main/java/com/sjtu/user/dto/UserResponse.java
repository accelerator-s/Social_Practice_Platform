package com.sjtu.user.dto;

import com.sjtu.support.security.PermissionCatalog;
import com.sjtu.user.domain.User;
import java.time.LocalDate;
import java.util.List;

public record UserResponse(
    Long id,
    String name,
    String studentId,
    String email,
    String role,
    String status,
    boolean emailVerified,
    String avatarColor,
    String avatarUrl,
    String phone,
    String college,
    String grade,
    String bio,
    LocalDate joinedAt,
    List<String> permissions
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
            user.getAvatarUrl(),
            user.getPhone(),
            user.getCollege(),
            user.getGradeLabel(),
            user.getBio(),
            user.getJoinedAt(),
            PermissionCatalog.forRole(user.getRole())
        );
    }
}
