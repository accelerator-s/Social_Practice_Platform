package com.sjtu.project.domain;

public enum ProjectMembershipRequestType {
    INVITATION,
    APPLICATION;

    public String apiValue() {
        return name().toLowerCase();
    }
}
