package com.sjtu.support.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security.rate-limit.email-verification")
public record EmailVerificationRateLimitProperties(
    RateLimitRule sendIp,
    RateLimitRule sendEmail,
    RateLimitRule verifyIp,
    RateLimitRule verifyEmail
) {
}