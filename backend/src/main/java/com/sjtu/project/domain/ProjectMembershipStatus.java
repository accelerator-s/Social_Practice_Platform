package com.sjtu.project.domain;

public enum ProjectMembershipStatus {
    PENDING,
    ACTIVE,
    LEAVE_REQUESTED,
    DECLINED,
    REJECTED,
    REMOVED,
    LEFT,
    CLOSED;

    public String apiValue() {
        return name().toLowerCase();
    }
}
