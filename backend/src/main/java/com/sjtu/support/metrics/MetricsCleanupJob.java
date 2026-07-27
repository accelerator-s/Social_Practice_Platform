package com.sjtu.support.metrics;

import com.sjtu.superadmin.repository.RequestMetricBucketRepository;
import com.sjtu.support.config.OpsProperties;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(prefix = "app.ops.scheduling", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MetricsCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(MetricsCleanupJob.class);
    private final RequestMetricBucketRepository metrics;
    private final OpsProperties properties;

    public MetricsCleanupJob(RequestMetricBucketRepository metrics, OpsProperties properties) {
        this.metrics = metrics;
        this.properties = properties;
    }

    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void cleanup() {
        long deleted = metrics.deleteByBucketStartBefore(Instant.now().minus(properties.metricsRetention()));
        if (deleted > 0) log.info("security_event=request_metrics_cleanup deleted={}", deleted);
    }
}
