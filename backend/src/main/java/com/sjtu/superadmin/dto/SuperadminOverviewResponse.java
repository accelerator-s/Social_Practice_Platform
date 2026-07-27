package com.sjtu.superadmin.dto;

public record SuperadminOverviewResponse(
    long onlineUsers,
    long requestsPerMin,
    long activeAlerts,
    double errorRate,
    long uptimeDays,
    long todayVisits
) {
}
