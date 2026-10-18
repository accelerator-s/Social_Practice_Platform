package com.sjtu.outcome.domain;

public enum OutcomeType {
    IMAGE("image"),
    VIDEO("video"),
    ARTICLE("article"),
    TEXT("text"),
    LINK("link");

    private final String apiValue;

    OutcomeType(String apiValue) {
        this.apiValue = apiValue;
    }

    public String apiValue() {
        return apiValue;
    }

    public static OutcomeType fromApi(String value) {
        if (value != null) {
            String normalized = value.trim().toLowerCase();
            for (OutcomeType type : values()) {
                if (type.apiValue.equals(normalized)) return type;
            }
        }
        return null;
    }
}
