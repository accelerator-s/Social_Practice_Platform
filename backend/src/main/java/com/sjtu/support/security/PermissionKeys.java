package com.sjtu.support.security;

public final class PermissionKeys {

    private PermissionKeys() {
    }

    public static final String ACCOUNT_READ_SELF = "account:read:self";
    public static final String ACCOUNT_UPDATE_SELF = "account:update:self";
    public static final String ACCOUNT_READ_ANY = "account:read:any";
    public static final String ACCOUNT_MANAGE_ANY = "account:manage:any";
    public static final String NOTIFICATION_READ_OWN = "notification:read:own";
    public static final String NOTIFICATION_UPDATE_OWN = "notification:update:own";

    public static final String REGISTRATION_CREATE = "registration:create";
    public static final String REGISTRATION_READ_SELF = "registration:read:self";
    public static final String REGISTRATION_CANCEL_SELF = "registration:cancel:self";

    public static final String ACTIVITY_MANAGE_OWN = "activity:manage:own";
    public static final String OUTCOME_CREATE_OWN = "outcome:create:own";
    public static final String OUTCOME_REVIEW = "outcome:review";

    public static final String PROJECT_CREATE = "project:create";
    public static final String PROJECT_READ_OWN = "project:read:own";
    public static final String PROJECT_UPDATE_OWN = "project:update:own";
    public static final String PROJECT_SUBMIT = "project:submit";
    public static final String PROJECT_REVIEW = "project:review";
    public static final String PROJECT_MANAGE = "project:manage";

    public static final String ADMIN_ACCESS = "admin:access";
    public static final String ADMIN_MANAGE = "admin:manage";
    public static final String SUPERADMIN_ACCESS = "superadmin:access";

    public static final String OPS_MONITOR = "ops:monitor";
    public static final String OPS_GOVERN = "ops:govern";
    public static final String OPS_ALERT_MANAGE = "ops:alert:manage";
    public static final String OPS_AUDIT_READ = "ops:audit:read";
}
