package com.sjtu.superadmin.service;

import com.sjtu.superadmin.dto.AdminUserResponse;
import com.sjtu.notification.domain.NotificationType;
import com.sjtu.notification.service.NotificationService;
import com.sjtu.notification.service.NotificationTemplates;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import com.sjtu.user.domain.UserStatus;
import com.sjtu.user.repository.UserRepository;
import java.util.List;
import java.util.Map;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SuperadminAdminService {

    private final UserRepository users;
    private final PermissionService permissions;
    private final NotificationService notifications;
    private final AuditLogService audit;

    public SuperadminAdminService(
        UserRepository users,
        PermissionService permissions,
        NotificationService notifications,
        AuditLogService audit
    ) {
        this.users = users;
        this.permissions = permissions;
        this.notifications = notifications;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<AdminUserResponse> listAdmins(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.ADMIN_MANAGE);
        return users.findByRoleOrderByIdAsc(Role.ADMIN)
            .stream()
            .map(AdminUserResponse::from)
            .toList();
    }

    @Transactional
    public AdminUserResponse promoteAdmin(AuthenticatedUser currentUser, Long userId, String ip) {
        permissions.requirePermission(currentUser, PermissionKeys.ADMIN_MANAGE);
        User user = findUserForUpdate(userId);
        if (user.getRole() == Role.SUPERADMIN) {
            throw new BusinessException(HttpStatus.CONFLICT, "USER_IS_SUPERADMIN", "该用户已是超级管理员");
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "USER_NOT_ACTIVE", "只能任命启用状态的用户");
        }
        if (!user.isEmailVerified()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "EMAIL_NOT_VERIFIED", "只能任命已完成邮箱验证的用户");
        }
        if (user.getRole() != Role.ADMIN) {
            user.setRole(Role.ADMIN);
            notifications.create(
                user.getId(),
                NotificationType.ACCOUNT,
                NotificationTemplates.ACCOUNT_PROMOTED_ADMIN,
                Map.of(),
                "account",
                user.getId(),
                "admin-promoted:" + user.getId() + ":" + Instant.now()
            );
            audit.record(
                currentUser.id(),
                currentUser.user().getName(),
                "admin.promote",
                "user",
                String.valueOf(user.getId()),
                user.getName(),
                ip
            );
        }
        return AdminUserResponse.from(user);
    }

    @Transactional
    public AdminUserResponse revokeAdmin(AuthenticatedUser currentUser, Long userId, String ip) {
        permissions.requirePermission(currentUser, PermissionKeys.ADMIN_MANAGE);
        User user = findUserForUpdate(userId);
        if (user.getRole() == Role.SUPERADMIN) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "CANNOT_REVOKE_SUPERADMIN", "不能撤销超级管理员");
        }
        if (user.getRole() == Role.ADMIN) {
            user.setRole(Role.STUDENT);
            notifications.create(
                user.getId(),
                NotificationType.ACCOUNT,
                NotificationTemplates.ACCOUNT_REVOKED_ADMIN,
                Map.of(),
                "account",
                user.getId(),
                "admin-revoked:" + user.getId() + ":" + Instant.now()
            );
            audit.record(
                currentUser.id(),
                currentUser.user().getName(),
                "admin.revoke",
                "user",
                String.valueOf(user.getId()),
                user.getName(),
                ip
            );
        }
        return AdminUserResponse.from(user);
    }

    private User findUserForUpdate(Long userId) {
        return users.findByIdForUpdate(userId)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "用户不存在"));
    }
}
