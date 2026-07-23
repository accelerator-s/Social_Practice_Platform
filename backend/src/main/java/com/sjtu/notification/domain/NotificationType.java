package com.sjtu.notification.domain;

public enum NotificationType {
    PROJECT,
    MEMBERSHIP,
    REGISTRATION,
    OUTCOME,
    ACCOUNT;

    public String apiValue() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
