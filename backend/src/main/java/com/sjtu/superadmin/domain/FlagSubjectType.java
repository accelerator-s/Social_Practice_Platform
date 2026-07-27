package com.sjtu.superadmin.domain;

public enum FlagSubjectType {
    USER,
    CONTENT;

    public String apiValue() {
        return name().toLowerCase();
    }
}
