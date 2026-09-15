package com.sjtu.support.security;

import com.sjtu.support.config.AccountActionRateLimitProperties;
import com.sjtu.support.config.EmailVerificationRateLimitProperties;
import com.sjtu.support.config.LoginProtectionProperties;
import com.sjtu.support.config.RateLimitRule;
import com.sjtu.support.config.RegisterRateLimitProperties;
import com.sjtu.support.exception.BusinessException;
import java.time.Instant;
import java.util.Locale;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RateLimitService {

    private final RegisterRateLimitProperties registerLimits;
    private final EmailVerificationRateLimitProperties emailVerificationLimits;
    private final LoginProtectionProperties loginLimits;
    private final AccountActionRateLimitProperties accountActionLimits;
    private final SecurityRateLimitRepository limits;
    private final SecurityAuditLogger auditLogger;
    private final ApplicationEventPublisher events;

    public RateLimitService(
        RegisterRateLimitProperties registerLimits,
        EmailVerificationRateLimitProperties emailVerificationLimits,
        LoginProtectionProperties loginLimits,
        AccountActionRateLimitProperties accountActionLimits,
        SecurityRateLimitRepository limits,
        SecurityAuditLogger auditLogger,
        ApplicationEventPublisher events
    ) {
        this.registerLimits = registerLimits;
        this.emailVerificationLimits = emailVerificationLimits;
        this.loginLimits = loginLimits;
        this.accountActionLimits = accountActionLimits;
        this.limits = limits;
        this.auditLogger = auditLogger;
        this.events = events;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = BusinessException.class)
    public void checkRegisterAllowed(String ip, String email) {
        hitOrThrow("register:ip:" + normalizeIp(ip), registerLimits.ip(), "REGISTER_RATE_LIMITED", "注册请求过于频繁，请稍后再试", ip, "ip");
        hitOrThrow("register:email:" + normalize(email), registerLimits.email(), "REGISTER_RATE_LIMITED", "注册请求过于频繁，请稍后再试", ip, "email");
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = BusinessException.class)
    public void checkVerificationEmailSendAllowed(String ip, String email) {
        hitOrThrow("email-send:ip:" + normalizeIp(ip), emailVerificationLimits.sendIp(), "EMAIL_VERIFICATION_RATE_LIMITED", "验证码请求过于频繁，请稍后再试", ip, "ip");
        hitOrThrow("email-send:email:" + normalize(email), emailVerificationLimits.sendEmail(), "EMAIL_VERIFICATION_RATE_LIMITED", "验证码请求过于频繁，请稍后再试", ip, "email");
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = BusinessException.class)
    public void checkVerificationAttemptAllowed(String ip, String email) {
        hitOrThrow("email-verify:ip:" + normalizeIp(ip), emailVerificationLimits.verifyIp(), "EMAIL_VERIFICATION_RATE_LIMITED", "验证码尝试过于频繁，请稍后再试", ip, "ip");
        hitOrThrow("email-verify:email:" + normalize(email), emailVerificationLimits.verifyEmail(), "EMAIL_VERIFICATION_RATE_LIMITED", "验证码尝试过于频繁，请稍后再试", ip, "email");
    }

    @Transactional(readOnly = true)
    public void checkLoginAllowed(String ip, String account) {
        ensureNotLocked("login:ip:" + normalizeIp(ip), "LOGIN_RATE_LIMITED", "登录失败次数过多，请稍后再试");
        ensureNotLocked("login:email:" + normalize(account), "LOGIN_RATE_LIMITED", "登录失败次数过多，请稍后再试");
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordLoginFailure(String ip, String account) {
        recordFailure("login:ip:" + normalizeIp(ip), loginLimits.ip());
        String normalizedAccount = normalize(account);
        SecurityRateLimit accountLimit = recordFailure("login:email:" + normalizedAccount, loginLimits.email());
        if (accountLimit != null) {
            events.publishEvent(new LoginAccountLockedEvent(normalizedAccount, accountLimit.getLockedUntil()));
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void clearLoginFailures(String account) {
        limits.deleteByRateKey("login:email:" + normalize(account));
    }

    @Transactional(readOnly = true)
    public void checkPasswordChangeAllowed(String ip, Long userId) {
        ensureNotLocked("password-change:ip:" + normalizeIp(ip), "PASSWORD_CHANGE_RATE_LIMITED", "密码校验失败次数过多，请稍后再试");
        ensureNotLocked("password-change:user:" + userId, "PASSWORD_CHANGE_RATE_LIMITED", "密码校验失败次数过多，请稍后再试");
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordPasswordChangeFailure(String ip, Long userId) {
        recordFailure("password-change:ip:" + normalizeIp(ip), loginLimits.ip());
        recordFailure("password-change:user:" + userId, loginLimits.email());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void clearPasswordChangeFailures(String ip, Long userId) {
        limits.deleteByRateKey("password-change:ip:" + normalizeIp(ip));
        limits.deleteByRateKey("password-change:user:" + userId);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void clearVerificationAttempts(String ip, String email) {
        limits.deleteByRateKey("email-verify:ip:" + normalizeIp(ip));
        limits.deleteByRateKey("email-verify:email:" + normalize(email));
    }

    private void hitOrThrow(
        String key,
        RateLimitRule rule,
        String error,
        String message,
        String ip,
        String keyType
    ) {
        Instant now = Instant.now();
        SecurityRateLimit limit = limitForUpdate(key, now);
        if (isLocked(limit, now)) {
            auditLogger.requestLimited(error, keyType, ip);
            throw tooManyRequests(error, message);
        }

        if (isExpired(limit, rule, now)) {
            limit.setRequestCount(1);
            limit.setWindowStartedAt(now);
            limit.setLockedUntil(null);
            limits.save(limit);
            return;
        }

        if (limit.getRequestCount() >= rule.maxAttempts()) {
            limit.setLockedUntil(now.plus(rule.lockDuration()));
            limits.save(limit);
            auditLogger.requestLimited(error, keyType, ip);
            throw tooManyRequests(error, message);
        }

        limit.setRequestCount(limit.getRequestCount() + 1);
        limits.save(limit);
    }

    private SecurityRateLimit recordFailure(String key, RateLimitRule rule) {
        Instant now = Instant.now();
        SecurityRateLimit limit = limitForUpdate(key, now);
        if (isLocked(limit, now)) return null;

        if (isExpired(limit, rule, now)) {
            limit.setRequestCount(1);
            limit.setWindowStartedAt(now);
            limit.setLockedUntil(null);
        } else {
            limit.setRequestCount(limit.getRequestCount() + 1);
        }

        boolean newlyLocked = limit.getRequestCount() >= rule.maxAttempts();
        if (newlyLocked) {
            limit.setLockedUntil(now.plus(rule.lockDuration()));
        }
        SecurityRateLimit saved = limits.save(limit);
        return newlyLocked ? saved : null;
    }

    private void ensureNotLocked(String key, String error, String message) {
        Instant now = Instant.now();
        limits.findByRateKey(key)
            .filter(limit -> isLocked(limit, now))
            .ifPresent(limit -> { throw tooManyRequests(error, message); });
    }

    private SecurityRateLimit limitForUpdate(String key, Instant now) {
        limits.insertIfMissing(key, now, now);
        return limits.findByRateKeyForUpdate(key)
            .orElseThrow(() -> new IllegalStateException("Rate limit row was not created: " + key));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = BusinessException.class)
    public void checkProfileSetupCompleteAllowed(String ip) {
        hitOrThrow(
            "profile-setup-complete:ip:" + normalizeIp(ip),
            accountActionLimits.setupCompleteIp(),
            "PROFILE_SETUP_RATE_LIMITED",
            "资料设置请求过于频繁，请稍后再试",
            ip,
            "ip"
        );
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = BusinessException.class)
    public void checkAvatarUploadAllowed(String ip, Long userId) {
        hitOrThrow(
            "avatar-upload:ip:" + normalizeIp(ip),
            accountActionLimits.avatarIp(),
            "AVATAR_RATE_LIMITED",
            "头像上传过于频繁，请稍后再试",
            ip,
            "ip"
        );
        hitOrThrow(
            "avatar-upload:user:" + userId,
            accountActionLimits.avatarUser(),
            "AVATAR_RATE_LIMITED",
            "头像上传过于频繁，请稍后再试",
            ip,
            "user"
        );
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = BusinessException.class)
    public void checkProjectCoverUploadAllowed(String ip, Long userId) {
        hitOrThrow(
            "project-cover-upload:ip:" + normalizeIp(ip),
            accountActionLimits.projectCoverIp(),
            "PROJECT_COVER_RATE_LIMITED",
            "项目封面上传过于频繁，请稍后再试",
            ip,
            "ip"
        );
        hitOrThrow(
            "project-cover-upload:user:" + userId,
            accountActionLimits.projectCoverUser(),
            "PROJECT_COVER_RATE_LIMITED",
            "项目封面上传过于频繁，请稍后再试",
            ip,
            "user"
        );
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = BusinessException.class)
    public void checkContentImageUploadAllowed(String ip, Long userId) {
        hitOrThrow(
            "content-image-upload:ip:" + normalizeIp(ip),
            accountActionLimits.contentImageIp(),
            "CONTENT_IMAGE_RATE_LIMITED",
            "正文图片上传过于频繁，请稍后再试",
            ip,
            "ip"
        );
        hitOrThrow(
            "content-image-upload:user:" + userId,
            accountActionLimits.contentImageUser(),
            "CONTENT_IMAGE_RATE_LIMITED",
            "正文图片上传过于频繁，请稍后再试",
            ip,
            "user"
        );
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = BusinessException.class)
    public void checkOutcomeUploadAllowed(String ip, Long userId) {
        hitOrThrow(
            "outcome-upload:ip:" + normalizeIp(ip),
            accountActionLimits.outcomeUploadIp(),
            "OUTCOME_UPLOAD_RATE_LIMITED",
            "成果上传过于频繁，请稍后再试",
            ip,
            "ip"
        );
        hitOrThrow(
            "outcome-upload:user:" + userId,
            accountActionLimits.outcomeUploadUser(),
            "OUTCOME_UPLOAD_RATE_LIMITED",
            "成果上传过于频繁，请稍后再试",
            ip,
            "user"
        );
    }

    private boolean isExpired(SecurityRateLimit limit, RateLimitRule rule, Instant now) {
        return limit.getWindowStartedAt().plus(rule.window()).isBefore(now);
    }

    private boolean isLocked(SecurityRateLimit limit, Instant now) {
        return limit.getLockedUntil() != null && limit.getLockedUntil().isAfter(now);
    }

    private BusinessException tooManyRequests(String error, String message) {
        return new BusinessException(HttpStatus.TOO_MANY_REQUESTS, error, message);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) return "blank";
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeIp(String value) {
        if (value == null || value.isBlank()) return "unknown";
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
