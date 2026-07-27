package com.sjtu.superadmin.domain;

public enum AlertLevel {
    CRITICAL,
    WARNING,
    INFO;

    public String apiValue() {
        return name().toLowerCase();
    }
}
