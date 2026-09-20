package com.sjtu.support.security;

import com.sjtu.support.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class PermissionService {

    public void requireAuthenticated(AuthenticatedUser currentUser) {
        if (currentUser == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "请先登录");
        }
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

    public boolean isAdmin(AuthenticatedUser currentUser) {
        return hasPermission(currentUser, PermissionKeys.ADMIN_ACCESS);
    }

    private BusinessException forbidden() {
        return new BusinessException(HttpStatus.FORBIDDEN, "FORBIDDEN", "权限不足");
    }
}
