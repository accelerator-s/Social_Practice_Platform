package com.sjtu.superadmin.dto;

import java.util.List;

public record OverviewTrendsResponse(
    List<RequestPoint> requestTrend,
    List<VisitPoint> visitTrend,
    List<UserPoint> userTrend,
    ReviewDistribution reviewDistribution
) {

    public record RequestPoint(String hour, long requests, long errors) {
    }

    public record VisitPoint(String date, long visits) {
    }

    public record UserPoint(String month, long newUsers) {
    }

    public record ReviewDistribution(StatusCounts projects, StatusCounts outcomes) {
    }

    public record StatusCounts(long pending, long approved, long rejected) {
    }
}
