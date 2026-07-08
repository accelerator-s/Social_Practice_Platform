package com.sjtu.support.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.auth.cleanup")
public record AuthCleanupProperties(
    boolean enabled,
    Duration fixedDelay,
    Duration verificationCodeRetention,
    Duration rateLimitRetention,
    Duration expiredSessionRetention,
    Duration revokedSessionRetention
) {
}