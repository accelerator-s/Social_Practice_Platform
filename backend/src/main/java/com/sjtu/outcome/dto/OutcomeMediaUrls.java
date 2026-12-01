package com.sjtu.outcome.dto;

import com.sjtu.outcome.domain.Outcome;
import com.sjtu.outcome.domain.OutcomeType;

public final class OutcomeMediaUrls {

    private OutcomeMediaUrls() {
    }

    public static String resource(Outcome outcome) {
        if (outcome.getResourceStorageKey() == null) return outcome.getUrl();
        return "/api/outcomes/" + outcome.getId() + "/resource";
    }

    public static String thumbnail(Outcome outcome) {
        if (outcome.getCoverStorageKey() != null) {
            return "/api/outcomes/" + outcome.getId() + "/cover";
        }
        if (outcome.getCover() != null && !outcome.getCover().isBlank()) return outcome.getCover();
        return outcome.getType() == OutcomeType.IMAGE ? resource(outcome) : null;
    }
}
