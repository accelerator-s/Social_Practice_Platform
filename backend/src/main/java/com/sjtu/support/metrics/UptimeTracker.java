package com.sjtu.support.metrics;

import java.time.Instant;
import org.springframework.stereotype.Component;

// 运行天数以进程真实启动时刻计，重启后归零，不假装连续。
@Component
public class UptimeTracker {

    private final Instant startedAt = Instant.now();

    public Instant startedAt() {
        return startedAt;
    }
}
