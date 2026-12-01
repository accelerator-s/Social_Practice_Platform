package com.sjtu.support.security;

public record AuthCleanupResult(
    long verificationCodes,
    long rateLimits,
    long sessions
) {
    public long total() {
        return verificationCodes + rateLimits + sessions;
    }
}