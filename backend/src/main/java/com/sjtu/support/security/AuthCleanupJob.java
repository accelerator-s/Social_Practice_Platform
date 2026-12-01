package com.sjtu.support.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.auth.cleanup", name = "enabled", havingValue = "true", matchIfMissing = true)
public class AuthCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(AuthCleanupJob.class);

    private final AuthCleanupService cleanupService;

    public AuthCleanupJob(AuthCleanupService cleanupService) {
        this.cleanupService = cleanupService;
    }

    @Scheduled(fixedDelayString = "${app.auth.cleanup.fixed-delay:PT1H}")
    public void cleanupExpiredAuthData() {
        AuthCleanupResult result = cleanupService.cleanupExpiredAuthData();
        if (result.total() > 0) {
            log.info(
                "security_event=auth_cleanup verification_codes={} rate_limits={} sessions={}",
                result.verificationCodes(),
                result.rateLimits(),
                result.sessions()
            );
        }
    }
}