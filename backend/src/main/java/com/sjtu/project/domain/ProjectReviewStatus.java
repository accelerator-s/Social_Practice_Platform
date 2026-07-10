package com.sjtu.project.domain;

public enum ProjectReviewStatus {
    DRAFT("draft"),
    SUBMITTED("pending"),
    APPROVED("approved"),
    REJECTED("rejected");

    private final String apiValue;

    ProjectReviewStatus(String apiValue) {
        this.apiValue = apiValue;
    }

    public String apiValue() {
        return apiValue;
    }
}
