package com.sjtu.user.domain;

public enum Role {
    STUDENT,
    ADMIN,
    SUPERADMIN;

    public String apiValue() {
        return name().toLowerCase();
    }
}