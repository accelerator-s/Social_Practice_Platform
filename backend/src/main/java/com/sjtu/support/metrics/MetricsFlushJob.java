package com.sjtu.support.metrics;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.ops.scheduling", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MetricsFlushJob {

    private final RequestMetricsCollector collector;

    public MetricsFlushJob(RequestMetricsCollector collector) {
        this.collector = collector;
    }

    // 每分钟第 5 秒执行，保证上一分钟的桶已经完整。
    @Scheduled(cron = "5 * * * * *")
    public void flush() {
        collector.flushCompleted();
    }
}
