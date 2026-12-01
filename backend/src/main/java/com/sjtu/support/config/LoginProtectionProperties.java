package com.sjtu.support.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security.login-protection")
public record LoginProtectionProperties(
    RateLimitRule ip,
    RateLimitRule email
) {
}