package com.sjtu.support.config;

import java.time.Duration;

public record RateLimitRule(
    int maxAttempts,
    Duration window,
    Duration lockDuration
) {
}