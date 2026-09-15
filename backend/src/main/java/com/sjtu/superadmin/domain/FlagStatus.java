package com.sjtu.superadmin.domain;

public enum FlagStatus {
    ACTIVE,
    HANDLED,
    ALLOWLISTED;

    public String apiValue() {
        return name().toLowerCase();
    }
}
