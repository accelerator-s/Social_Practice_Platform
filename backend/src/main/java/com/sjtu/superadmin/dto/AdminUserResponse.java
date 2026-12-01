package com.sjtu.superadmin.dto;

import com.sjtu.support.security.PermissionCatalog;
import com.sjtu.user.domain.User;
import java.time.LocalDate;
import java.util.List;

// 管理员任免视图只暴露身份与角色信息；手机号、简介等个人资料仅经本人 /api/account 接口返回。
public record AdminUserResponse(
    Long id,
    String name,
    String studentId,
    String email,
    String role,
    String status,
    boolean emailVerified,
    LocalDate joinedAt,
    List<String> permissions
) {
    public static AdminUserResponse from(User user) {
        return new AdminUserResponse(
            user.getId(),
            user.getName(),
            user.getStudentId(),
            user.getEmail(),
            user.getRole().apiValue(),
            user.getStatus().apiValue(),
            user.isEmailVerified(),
            user.getJoinedAt(),
            PermissionCatalog.forRole(user.getRole())
        );
    }
}
