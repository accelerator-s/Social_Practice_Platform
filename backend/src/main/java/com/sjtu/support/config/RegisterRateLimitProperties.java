package com.sjtu.support.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security.rate-limit.register")
public record RegisterRateLimitProperties(
    RateLimitRule ip,
    RateLimitRule email
) {
}