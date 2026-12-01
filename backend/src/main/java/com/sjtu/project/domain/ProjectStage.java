package com.sjtu.project.domain;

public enum ProjectStage {
    ONGOING,
    COMPLETED;

    public String apiValue() {
        return name().toLowerCase();
    }
}
