package com.sjtu.support.security;

public final class PermissionKeys {

    private PermissionKeys() {
    }

    public static final String ACCOUNT_READ_SELF = "account:read:self";
    public static final String ACCOUNT_UPDATE_SELF = "account:update:self";
    public static final String ACCOUNT_READ_ANY = "account:read:any";

    public static final String REGISTRATION_CREATE = "registration:create";
    public static final String REGISTRATION_READ_SELF = "registration:read:self";

    public static final String ADMIN_ACCESS = "admin:access";
    public static final String ADMIN_MANAGE = "admin:manage";
    public static final String SUPERADMIN_ACCESS = "superadmin:access";
}