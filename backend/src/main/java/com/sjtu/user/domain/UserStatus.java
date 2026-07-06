package com.sjtu.user.domain;

public enum UserStatus {
    ACTIVE,
    DISABLED;

    public String apiValue() {
        return name().toLowerCase();
    }
}