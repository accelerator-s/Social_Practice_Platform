package com.sjtu.support.security;

import com.sjtu.support.config.AccountActionRateLimitProperties;
import com.sjtu.support.config.EmailVerificationRateLimitProperties;
import com.sjtu.support.config.LoginProtectionProperties;
import com.sjtu.support.config.RateLimitRule;
import com.sjtu.support.config.RegisterRateLimitProperties;
import com.sjtu.support.exception.BusinessException;
import java.time.Instant;
import java.util.Locale;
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

    public RateLimitService(
        RegisterRateLimitProperties registerLimits,
        EmailVerificationRateLimitProperties emailVerificationLimits,
        LoginProtectionProperties loginLimits,
        AccountActionRateLimitProperties accountActionLimits,
        SecurityRateLimitRepository limits,
        SecurityAuditLogger auditLogger
    ) {
        this.registerLimits = registerLimits;
        this.emailVerificationLimits = emailVerificationLimits;
        this.loginLimits = loginLimits;
        this.accountActionLimits = accountActionLimits;
        this.limits = limits;
        this.auditLogger = auditLogger;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = BusinessException.class)
    public void checkRegisterAllowed(String ip, String email) {
        hitOrThrow("register:ip:" + normalizeIp(ip), registerLimits.ip(), "REGISTER_RATE_LIMITED", "\u6ce8\u518c\u8bf7\u6c42\u8fc7\u4e8e\u9891\u7e41\uff0c\u8bf7\u7a0d\u540e\u518d\u8bd5", ip, "ip");
        hitOrThrow("register:email:" + normalize(email), registerLimits.email(), "REGISTER_RATE_LIMITED", "\u6ce8\u518c\u8bf7\u6c42\u8fc7\u4e8e\u9891\u7e41\uff0c\u8bf7\u7a0d\u540e\u518d\u8bd5", ip, "email");
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = BusinessException.class)
    public void checkVerificationEmailSendAllowed(String ip, String email) {
        hitOrThrow("email-send:ip:" + normalizeIp(ip), emailVerificationLimits.sendIp(), "EMAIL_VERIFICATION_RATE_LIMITED", "\u9a8c\u8bc1\u7801\u8bf7\u6c42\u8fc7\u4e8e\u9891\u7e41\uff0c\u8bf7\u7a0d\u540e\u518d\u8bd5", ip, "ip");
        hitOrThrow("email-send:email:" + normalize(email), emailVerificationLimits.sendEmail(), "EMAIL_VERIFICATION_RATE_LIMITED", "\u9a8c\u8bc1\u7801\u8bf7\u6c42\u8fc7\u4e8e\u9891\u7e41\uff0c\u8bf7\u7a0d\u540e\u518d\u8bd5", ip, "email");
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = BusinessException.class)
    public void checkVerificationAttemptAllowed(String ip, String email) {
        hitOrThrow("email-verify:ip:" + normalizeIp(ip), emailVerificationLimits.verifyIp(), "EMAIL_VERIFICATION_RATE_LIMITED", "\u9a8c\u8bc1\u7801\u5c1d\u8bd5\u8fc7\u4e8e\u9891\u7e41\uff0c\u8bf7\u7a0d\u540e\u518d\u8bd5", ip, "ip");
        hitOrThrow("email-verify:email:" + normalize(email), emailVerificationLimits.verifyEmail(), "EMAIL_VERIFICATION_RATE_LIMITED", "\u9a8c\u8bc1\u7801\u5c1d\u8bd5\u8fc7\u4e8e\u9891\u7e41\uff0c\u8bf7\u7a0d\u540e\u518d\u8bd5", ip, "email");
    }

    @Transactional(readOnly = true)
    public void checkLoginAllowed(String ip, String account) {
        ensureNotSpraying(normalizeIp(ip));
        ensureNotLocked("login:email:" + normalize(account), "LOGIN_RATE_LIMITED", "\u767b\u5f55\u5931\u8d25\u6b21\u6570\u8fc7\u591a\uff0c\u8bf7\u7a0d\u540e\u518d\u8bd5");
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordLoginFailure(String ip, String account) {
        recordFailure("login:email:" + normalize(account), loginLimits.email());
        // IP \u7ef4\u5ea6\uff1a\u8bb0\u4e00\u884c\u300c\u8be5 IP \u649e\u8fc7\u8be5\u8d26\u53f7\u300d\u7684\u55b7\u6d12\u6807\u8bb0\uff0c\u6309\u4e0d\u540c\u8d26\u53f7\u6570\u5224\u65ad\u6a2a\u5411\u649e\u5e93\uff0c\u907f\u514d\u540c IP \u6b63\u5e38\u7528\u6237\u8fde\u5750\u3002
        Instant now = Instant.now();
        limits.insertIfMissing("login:spray:" + normalizeIp(ip) + ":" + normalize(account), now, now);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void clearLoginFailures(String ip, String account) {
        limits.deleteByRateKey("login:email:" + normalize(account));
        limits.deleteByRateKey("login:spray:" + normalizeIp(ip) + ":" + normalize(account));
    }

    @Transactional(readOnly = true)
    public void checkPasswordChangeAllowed(String ip, Long userId) {
        ensureNotLocked("password-change:ip:" + normalizeIp(ip), "PASSWORD_CHANGE_RATE_LIMITED", "\u5bc6\u7801\u6821\u9a8c\u5931\u8d25\u6b21\u6570\u8fc7\u591a\uff0c\u8bf7\u7a0d\u540e\u518d\u8bd5");
        ensureNotLocked("password-change:user:" + userId, "PASSWORD_CHANGE_RATE_LIMITED", "\u5bc6\u7801\u6821\u9a8c\u5931\u8d25\u6b21\u6570\u8fc7\u591a\uff0c\u8bf7\u7a0d\u540e\u518d\u8bd5");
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

    private void recordFailure(String key, RateLimitRule rule) {
        Instant now = Instant.now();
        SecurityRateLimit limit = limitForUpdate(key, now);
        if (isLocked(limit, now)) return;

        if (isExpired(limit, rule, now)) {
            limit.setRequestCount(1);
            limit.setWindowStartedAt(now);
            limit.setLockedUntil(null);
        } else {
            limit.setRequestCount(limit.getRequestCount() + 1);
        }

        if (limit.getRequestCount() >= rule.maxAttempts()) {
            limit.setLockedUntil(now.plus(rule.lockDuration()));
        }
        limits.save(limit);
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

    // 按 IP 检测密码喷洒：窗口内失败波及的不同账号数达到阈值即拦。阈值来自 login-protection.ip.max-attempts，
    // 语义已从「总失败次数」改为「不同账号数」；lock-duration 对该维度不再使用，窗口滑过即自然解除。
    private void ensureNotSpraying(String ip) {
        Instant windowStart = Instant.now().minus(loginLimits.ip().window());
        long accounts = limits.countActiveByRateKeyPrefix("login:spray:" + ip + ":%", windowStart);
        if (accounts >= loginLimits.ip().maxAttempts()) {
            auditLogger.requestLimited("LOGIN_RATE_LIMITED", "ip", ip);
            throw tooManyRequests("LOGIN_RATE_LIMITED", "登录失败次数过多，请稍后再试");
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = BusinessException.class)
    public void checkProfileSetupPreviewAllowed(String ip) {
        hitOrThrow(
            "profile-setup-preview:ip:" + normalizeIp(ip),
            accountActionLimits.setupPreviewIp(),
            "PROFILE_SETUP_RATE_LIMITED",
            "资料设置请求过于频繁，请稍后再试",
            ip,
            "ip"
        );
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
