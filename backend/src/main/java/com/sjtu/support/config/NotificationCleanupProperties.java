package com.sjtu.support.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.notification.cleanup")
public record NotificationCleanupProperties(
    boolean enabled,
    Duration fixedDelay,
    Duration readRetention,
    Duration unreadRetention
) {
}
