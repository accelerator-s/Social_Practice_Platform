package com.sjtu.support.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security.rate-limit.account-action")
public record AccountActionRateLimitProperties(
    RateLimitRule setupPreviewIp,
    RateLimitRule setupCompleteIp,
    RateLimitRule avatarIp,
    RateLimitRule avatarUser,
    RateLimitRule projectCoverIp,
    RateLimitRule projectCoverUser,
    RateLimitRule contentImageIp,
    RateLimitRule contentImageUser,
    RateLimitRule outcomeUploadIp,
    RateLimitRule outcomeUploadUser
) {
}
