package com.sjtu.superadmin.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.ops.scheduling", name = "enabled", havingValue = "true", matchIfMissing = true)
public class GovernanceScanJob {

    private final GovernanceScanService scanner;

    public GovernanceScanJob(GovernanceScanService scanner) {
        this.scanner = scanner;
    }

    @Scheduled(cron = "0 */10 * * * *")
    public void scan() {
        scanner.scanOnce();
    }
}
