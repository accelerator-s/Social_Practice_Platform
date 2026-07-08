package com.sjtu.support.security;

import com.sjtu.user.domain.Role;
import java.util.ArrayList;
import java.util.List;

public final class PermissionCatalog {

    private PermissionCatalog() {
    }

    public static List<String> forRole(Role role) {
        List<String> permissions = new ArrayList<>();
        permissions.add("account:read:self");
        permissions.add("account:update:self");
        permissions.add("registration:create");
        permissions.add("registration:read:self");

        if (role == Role.ADMIN || role == Role.SUPERADMIN) {
            permissions.add("admin:access");
            permissions.add("account:read:any");
        }
        if (role == Role.SUPERADMIN) {
            permissions.add("superadmin:access");
            permissions.add("admin:manage");
        }
        return List.copyOf(permissions);
    }
}