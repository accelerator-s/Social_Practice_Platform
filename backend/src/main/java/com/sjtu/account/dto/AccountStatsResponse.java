package com.sjtu.account.dto;

public record AccountStatsResponse(
    long registeredActivities,
    long activeProjects,
    long submittedResults,
    long notifications
) {
    public static AccountStatsResponse empty() {
        return new AccountStatsResponse(0, 0, 0, 0);
    }
}