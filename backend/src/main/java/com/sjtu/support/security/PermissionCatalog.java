package com.sjtu.support.security;

import com.sjtu.user.domain.Role;
import java.util.ArrayList;
import java.util.List;

public final class PermissionCatalog {

    private PermissionCatalog() {
    }

    public static List<String> forRole(Role role) {
        List<String> permissions = new ArrayList<>();
        permissions.add(PermissionKeys.ACCOUNT_READ_SELF);
        permissions.add(PermissionKeys.ACCOUNT_UPDATE_SELF);
        permissions.add(PermissionKeys.NOTIFICATION_READ_OWN);
        permissions.add(PermissionKeys.NOTIFICATION_UPDATE_OWN);
        permissions.add(PermissionKeys.REGISTRATION_CREATE);
        permissions.add(PermissionKeys.REGISTRATION_READ_SELF);
        permissions.add(PermissionKeys.REGISTRATION_CANCEL_SELF);
        permissions.add(PermissionKeys.PROJECT_CREATE);
        permissions.add(PermissionKeys.PROJECT_READ_OWN);
        permissions.add(PermissionKeys.PROJECT_UPDATE_OWN);
        permissions.add(PermissionKeys.PROJECT_SUBMIT);
        permissions.add(PermissionKeys.ACTIVITY_MANAGE_OWN);
        permissions.add(PermissionKeys.OUTCOME_CREATE_OWN);

        if (role == Role.ADMIN || role == Role.SUPERADMIN) {
            permissions.add(PermissionKeys.ADMIN_ACCESS);
            permissions.add(PermissionKeys.ACCOUNT_READ_ANY);
            permissions.add(PermissionKeys.PROJECT_REVIEW);
            permissions.add(PermissionKeys.PROJECT_MANAGE);
            permissions.add(PermissionKeys.OUTCOME_REVIEW);
        }
        if (role == Role.SUPERADMIN) {
            permissions.add(PermissionKeys.SUPERADMIN_ACCESS);
            permissions.add(PermissionKeys.ADMIN_MANAGE);
            permissions.add(PermissionKeys.ACCOUNT_MANAGE_ANY);
            permissions.add(PermissionKeys.OPS_MONITOR);
            permissions.add(PermissionKeys.OPS_GOVERN);
            permissions.add(PermissionKeys.OPS_ALERT_MANAGE);
            permissions.add(PermissionKeys.OPS_AUDIT_READ);
        }
        return List.copyOf(permissions);
    }
}
