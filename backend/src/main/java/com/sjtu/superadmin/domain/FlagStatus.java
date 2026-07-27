package com.sjtu.superadmin.domain;

public enum FlagStatus {
    ACTIVE,
    HANDLED;

    public String apiValue() {
        return name().toLowerCase();
    }
}
