package com.sjtu.superadmin.dto;

import java.util.List;

public record RunStatsResponse(
    Totals totals,
    List<MonthlyPoint> monthly
) {

    public record Totals(long users, long projects, long results, long visitsToday) {
    }

    public record MonthlyPoint(String month, long visits, long newUsers, long newProjects, long newResults) {
    }
}
