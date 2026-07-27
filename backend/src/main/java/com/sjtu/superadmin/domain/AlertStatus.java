package com.sjtu.superadmin.domain;

public enum AlertStatus {
    FIRING,
    ACKNOWLEDGED,
    SILENCED;

    public String apiValue() {
        return name().toLowerCase();
    }
}
