package com.sjtu.notification.service;

import com.sjtu.notification.repository.NotificationRepository;
import com.sjtu.support.config.NotificationCleanupProperties;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(prefix = "app.notification.cleanup", name = "enabled", havingValue = "true", matchIfMissing = true)
public class NotificationCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(NotificationCleanupJob.class);
    private final NotificationRepository notifications;
    private final NotificationCleanupProperties properties;

    public NotificationCleanupJob(NotificationRepository notifications, NotificationCleanupProperties properties) {
        this.notifications = notifications;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${app.notification.cleanup.fixed-delay:PT24H}")
    @Transactional
    public void cleanup() {
        Instant now = Instant.now();
        int deleted = notifications.deleteExpired(
            now.minus(properties.readRetention()),
            now.minus(properties.unreadRetention())
        );
        if (deleted > 0) log.info("security_event=notification_cleanup deleted={}", deleted);
    }
}
