package com.sjtu.support.security;

import com.sjtu.auth.repository.AuthSessionRepository;
import com.sjtu.auth.repository.EmailVerificationCodeRepository;
import com.sjtu.support.config.AuthCleanupProperties;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthCleanupService {

    private final AuthCleanupProperties properties;
    private final EmailVerificationCodeRepository verificationCodes;
    private final SecurityRateLimitRepository rateLimits;
    private final AuthSessionRepository sessions;

    public AuthCleanupService(
        AuthCleanupProperties properties,
        EmailVerificationCodeRepository verificationCodes,
        SecurityRateLimitRepository rateLimits,
        AuthSessionRepository sessions
    ) {
        this.properties = properties;
        this.verificationCodes = verificationCodes;
        this.rateLimits = rateLimits;
        this.sessions = sessions;
    }

    @Transactional
    public AuthCleanupResult cleanupExpiredAuthData() {
        Instant now = Instant.now();

        Instant verificationCutoff = now.minus(properties.verificationCodeRetention());
        long deletedVerificationCodes = verificationCodes.deleteByExpiresAtBefore(verificationCutoff)
            + verificationCodes.deleteByConsumedAtBefore(verificationCutoff);

        Instant rateLimitCutoff = now.minus(properties.rateLimitRetention());
        long deletedRateLimits = rateLimits.deleteByUpdatedAtBeforeAndLockedUntilIsNull(rateLimitCutoff)
            + rateLimits.deleteByUpdatedAtBeforeAndLockedUntilBefore(rateLimitCutoff, now);

        long deletedSessions = sessions.deleteByExpiresAtBefore(now.minus(properties.expiredSessionRetention()))
            + sessions.deleteByRevokedAtBefore(now.minus(properties.revokedSessionRetention()));

        return new AuthCleanupResult(deletedVerificationCodes, deletedRateLimits, deletedSessions);
    }
}