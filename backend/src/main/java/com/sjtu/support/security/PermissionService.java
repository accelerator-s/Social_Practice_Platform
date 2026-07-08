package com.sjtu.support.security;

import com.sjtu.support.exception.BusinessException;
import com.sjtu.user.domain.Role;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class PermissionService {

    public void requireAuthenticated(AuthenticatedUser currentUser) {
        if (currentUser == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "\u8bf7\u5148\u767b\u5f55");
        }
    }

    public List<String> permissionsOf(AuthenticatedUser currentUser) {
        requireAuthenticated(currentUser);
        return PermissionCatalog.forRole(currentUser.user().getRole());
    }

    public boolean hasPermission(AuthenticatedUser currentUser, String permission) {
        if (currentUser == null || permission == null || permission.isBlank()) return false;
        return PermissionCatalog.forRole(currentUser.user().getRole()).contains(permission);
    }

    public void requirePermission(AuthenticatedUser currentUser, String permission) {
        requireAuthenticated(currentUser);
        if (!hasPermission(currentUser, permission)) {
            throw forbidden();
        }
    }

    public void requireSelf(AuthenticatedUser currentUser, Long userId) {
        requireAuthenticated(currentUser);
        if (!currentUser.id().equals(userId)) {
            throw forbidden();
        }
    }

    public void requireSelfOrAdmin(AuthenticatedUser currentUser, Long userId) {
        requireAuthenticated(currentUser);
        if (!currentUser.id().equals(userId) && !hasPermission(currentUser, PermissionKeys.ADMIN_ACCESS)) {
            throw forbidden();
        }
    }

    public void requireAdmin(AuthenticatedUser currentUser) {
        requirePermission(currentUser, PermissionKeys.ADMIN_ACCESS);
    }

    public void requireSuperadmin(AuthenticatedUser currentUser) {
        requirePermission(currentUser, PermissionKeys.SUPERADMIN_ACCESS);
    }

    public boolean isAdmin(AuthenticatedUser currentUser) {
        return hasPermission(currentUser, PermissionKeys.ADMIN_ACCESS);
    }

    public boolean isSuperadmin(AuthenticatedUser currentUser) {
        return hasPermission(currentUser, PermissionKeys.SUPERADMIN_ACCESS);
    }

    public boolean hasRole(AuthenticatedUser currentUser, Role role) {
        return currentUser != null && currentUser.user().getRole() == role;
    }

    private BusinessException forbidden() {
        return new BusinessException(HttpStatus.FORBIDDEN, "FORBIDDEN", "\u6743\u9650\u4e0d\u8db3");
    }
}