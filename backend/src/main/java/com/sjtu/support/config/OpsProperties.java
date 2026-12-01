package com.sjtu.support.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.ops")
public record OpsProperties(
    Duration alertWindow,
    double errorRateThreshold,
    int p95Threshold,
    int p95MinRequests,
    int loginLockThreshold,
    int uploadRejectThreshold,
    Duration refireWindow,
    Duration metricsRetention
) {
}
