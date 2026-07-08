package com.sjtu.support.security;

import com.sjtu.support.exception.BusinessException;
import com.sjtu.user.domain.Role;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class PermissionService {

    public void requireAuthenticated(AuthenticatedUser currentUser) {
        if (currentUser == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "\u8bf7\u5148\u767b\u5f55");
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
        if (!currentUser.id().equals(userId) && !isAdmin(currentUser)) {
            throw forbidden();
        }
    }

    public void requireAdmin(AuthenticatedUser currentUser) {
        requireAuthenticated(currentUser);
        if (!isAdmin(currentUser)) {
            throw forbidden();
        }
    }

    public void requireSuperadmin(AuthenticatedUser currentUser) {
        requireAuthenticated(currentUser);
        if (currentUser.user().getRole() != Role.SUPERADMIN) {
            throw forbidden();
        }
    }

    public boolean isAdmin(AuthenticatedUser currentUser) {
        Role role = currentUser.user().getRole();
        return role == Role.ADMIN || role == Role.SUPERADMIN;
    }

    private BusinessException forbidden() {
        return new BusinessException(HttpStatus.FORBIDDEN, "FORBIDDEN", "\u6743\u9650\u4e0d\u8db3");
    }
}