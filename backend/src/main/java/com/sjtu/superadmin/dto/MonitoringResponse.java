package com.sjtu.superadmin.dto;

import java.util.List;

public record MonitoringResponse(
    List<TrafficPoint> traffic,
    List<EndpointMetric> endpoints
) {

    public record TrafficPoint(String time, long requests, long errors) {
    }

    public record EndpointMetric(String path, double qps, int p95, double errRate, long requests, long errors) {
    }
}
