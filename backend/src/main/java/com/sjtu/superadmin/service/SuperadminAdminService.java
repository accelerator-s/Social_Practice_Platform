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

    public SuperadminAdminService(
        UserRepository users,
        PermissionService permissions,
        NotificationService notifications
    ) {
        this.users = users;
        this.permissions = permissions;
        this.notifications = notifications;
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
    public AdminUserResponse promoteAdmin(AuthenticatedUser currentUser, Long userId) {
        permissions.requirePermission(currentUser, PermissionKeys.ADMIN_MANAGE);
        User user = findUserForUpdate(userId);
        if (user.getRole() == Role.SUPERADMIN) {
            throw new BusinessException(HttpStatus.CONFLICT, "USER_IS_SUPERADMIN", "\u8be5\u7528\u6237\u5df2\u662f\u8d85\u7ea7\u7ba1\u7406\u5458");
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "USER_NOT_ACTIVE", "\u53ea\u80fd\u4efb\u547d\u542f\u7528\u72b6\u6001\u7684\u7528\u6237");
        }
        if (!user.isEmailVerified()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "EMAIL_NOT_VERIFIED", "\u53ea\u80fd\u4efb\u547d\u5df2\u5b8c\u6210\u90ae\u7bb1\u9a8c\u8bc1\u7684\u7528\u6237");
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
        }
        return AdminUserResponse.from(user);
    }

    @Transactional
    public AdminUserResponse revokeAdmin(AuthenticatedUser currentUser, Long userId) {
        permissions.requirePermission(currentUser, PermissionKeys.ADMIN_MANAGE);
        User user = findUserForUpdate(userId);
        if (user.getRole() == Role.SUPERADMIN) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "CANNOT_REVOKE_SUPERADMIN", "\u4e0d\u80fd\u64a4\u9500\u8d85\u7ea7\u7ba1\u7406\u5458");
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
        }
        return AdminUserResponse.from(user);
    }

    private User findUserForUpdate(Long userId) {
        return users.findByIdForUpdate(userId)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "\u7528\u6237\u4e0d\u5b58\u5728"));
    }
}
