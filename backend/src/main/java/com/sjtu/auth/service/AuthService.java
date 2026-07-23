package com.sjtu.auth.service;

import com.sjtu.auth.domain.EmailVerificationCode;
import com.sjtu.auth.dto.LoginRequest;
import com.sjtu.auth.dto.LoginResponse;
import com.sjtu.auth.dto.OkResponse;
import com.sjtu.auth.dto.PasswordResetCodeRequest;
import com.sjtu.auth.dto.PasswordResetRequest;
import com.sjtu.auth.dto.PasswordResetStartResponse;
import com.sjtu.auth.dto.RegisterRequest;
import com.sjtu.auth.dto.RegisterResponse;
import com.sjtu.auth.dto.VerifyEmailRequest;
import com.sjtu.auth.dto.VerifyEmailResponse;
import com.sjtu.auth.repository.EmailVerificationCodeRepository;
import com.sjtu.account.service.AccountService;
import com.sjtu.support.config.EmailVerificationProperties;
import com.sjtu.support.email.EmailSendException;
import com.sjtu.support.email.EmailSender;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthProperties;
import com.sjtu.support.security.ClientIpResolver;
import com.sjtu.support.security.PasswordPolicyService;
import com.sjtu.support.security.RateLimitService;
import com.sjtu.support.security.SecurityAuditLogger;
import com.sjtu.support.security.TokenService;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import com.sjtu.user.domain.UserStatus;
import com.sjtu.user.dto.UserResponse;
import com.sjtu.user.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final String SJTU_EMAIL_DOMAIN = "sjtu.edu.cn";
    private final UserRepository users;
    private final EmailVerificationCodeRepository verificationCodes;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicyService passwordPolicy;
    private final RateLimitService rateLimits;
    private final SecurityAuditLogger auditLogger;
    private final TokenService tokenService;
    private final AuthProperties properties;
    private final EmailVerificationProperties emailVerificationProperties;
    private final EmailSender emailSender;
    private final AccountService accountService;
    private final ClientIpResolver clientIpResolver;
    private final SecureRandom random = new SecureRandom();

    public AuthService(
        UserRepository users,
        EmailVerificationCodeRepository verificationCodes,
        PasswordEncoder passwordEncoder,
        PasswordPolicyService passwordPolicy,
        RateLimitService rateLimits,
        SecurityAuditLogger auditLogger,
        TokenService tokenService,
        AuthProperties properties,
        EmailVerificationProperties emailVerificationProperties,
        EmailSender emailSender,
        AccountService accountService,
        ClientIpResolver clientIpResolver
    ) {
        this.users = users;
        this.verificationCodes = verificationCodes;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicy = passwordPolicy;
        this.rateLimits = rateLimits;
        this.auditLogger = auditLogger;
        this.tokenService = tokenService;
        this.properties = properties;
        this.emailVerificationProperties = emailVerificationProperties;
        this.emailSender = emailSender;
        this.accountService = accountService;
        this.clientIpResolver = clientIpResolver;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request, HttpServletRequest servletRequest) {
        ensurePasswordConfirmed(request.password(), request.confirm());
        passwordPolicy.validateForRegistration(request.password());

        String email = normalizeEmail(request.email());
        ensureSjtuEmail(email);
        String ip = clientIp(servletRequest);
        rateLimits.checkRegisterAllowed(ip, email);

        String studentId = normalizeOptional(request.studentId());
        User user = users.findByEmailIgnoreCase(email).orElse(null);
        if (user != null) {
            if (user.isEmailVerified() || user.getStatus() == UserStatus.DISABLED) {
                throw new BusinessException(HttpStatus.CONFLICT, "EMAIL_ALREADY_USED", "\u90ae\u7bb1\u5df2\u88ab\u6ce8\u518c");
            }
            rateLimits.checkVerificationEmailSendAllowed(ip, email);
            String code = createVerificationCode(email, EmailVerificationCode.PURPOSE_REGISTER, servletRequest);
            sendRegisterVerificationEmail(email, code);
            auditLogger.registerAccepted(email, ip);
            return RegisterResponse.success(email, emailVerificationProperties.devCodeResponse() ? code : null);
        }

        ensureStudentIdAvailable(studentId, null);
        rateLimits.checkVerificationEmailSendAllowed(ip, email);

        user = new User();
        user.setEmail(email);
        user.setRole(Role.STUDENT);
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(false);
        user.setName(request.name().trim());
        user.setStudentId(studentId);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        users.save(user);

        String code = createVerificationCode(email, EmailVerificationCode.PURPOSE_REGISTER, servletRequest);
        sendRegisterVerificationEmail(email, code);
        auditLogger.registerAccepted(email, ip);
        return RegisterResponse.success(email, emailVerificationProperties.devCodeResponse() ? code : null);
    }

    @Transactional
    public VerifyEmailResponse verifyEmail(VerifyEmailRequest request, HttpServletRequest servletRequest) {
        String email = normalizeEmail(request.email());
        String ip = clientIp(servletRequest);
        rateLimits.checkVerificationAttemptAllowed(ip, email);

        User user = users.findByEmailIgnoreCase(email).orElseThrow(this::invalidVerificationCode);
        if (user.isEmailVerified()) {
            rateLimits.clearVerificationAttempts(ip, email);
            throw invalidVerificationCode();
        }

        EmailVerificationCode verificationCode = activeVerificationCode(email, EmailVerificationCode.PURPOSE_REGISTER);
        if (!passwordEncoder.matches(request.code(), verificationCode.getCodeHash())) {
            throw invalidVerificationCode();
        }

        consumeVerificationCode(verificationCode);
        user.setEmailVerified(true);
        rateLimits.clearVerificationAttempts(ip, email);
        auditLogger.emailVerified(email, ip);
        return VerifyEmailResponse.success(accountService.issueProfileSetup(user));
    }

    @Transactional
    public PasswordResetStartResponse requestPasswordReset(PasswordResetCodeRequest request, HttpServletRequest servletRequest) {
        String email = normalizeEmail(request.email());
        ensureSjtuEmail(email);
        String ip = clientIp(servletRequest);
        rateLimits.checkVerificationEmailSendAllowed(ip, email);

        User user = users.findByEmailIgnoreCase(email).orElse(null);
        if (user == null || user.getStatus() != UserStatus.ACTIVE || !user.isEmailVerified()) {
            return PasswordResetStartResponse.success(newFlowCode());
        }

        String code = createVerificationCode(email, EmailVerificationCode.PURPOSE_PASSWORD_RESET, servletRequest);
        String flowCode = newFlowCode();
        activeVerificationCode(email, EmailVerificationCode.PURPOSE_PASSWORD_RESET)
            .setFlowTokenHash(passwordEncoder.encode(flowCode));
        sendPasswordResetEmail(email, code);
        return PasswordResetStartResponse.success(flowCode);
    }

    @Transactional
    public OkResponse resetPassword(PasswordResetRequest request, HttpServletRequest servletRequest) {
        ensurePasswordConfirmed(request.password(), request.confirm());
        passwordPolicy.validateForRegistration(request.password());

        String email = normalizeEmail(request.email());
        ensureSjtuEmail(email);
        String ip = clientIp(servletRequest);
        rateLimits.checkVerificationAttemptAllowed(ip, email);

        User user = users.findByEmailIgnoreCase(email).orElseThrow(this::invalidVerificationCode);
        if (user.getStatus() != UserStatus.ACTIVE || !user.isEmailVerified()) {
            throw invalidVerificationCode();
        }

        EmailVerificationCode verificationCode = activeVerificationCode(email, EmailVerificationCode.PURPOSE_PASSWORD_RESET);
        if (verificationCode.getFlowTokenHash() == null
            || !passwordEncoder.matches(request.flowCode(), verificationCode.getFlowTokenHash())
            || !passwordEncoder.matches(request.code(), verificationCode.getCodeHash())) {
            throw invalidVerificationCode();
        }

        consumeVerificationCode(verificationCode);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        tokenService.revokeUserSessions(user.getId());
        rateLimits.clearVerificationAttempts(ip, email);
        rateLimits.clearLoginFailures(ip, email);
        return OkResponse.success();
    }

    @Transactional
    public LoginResponse login(LoginRequest request, HttpServletRequest servletRequest, HttpServletResponse response) {
        String account = resolveLoginAccount(request.account());
        String ip = clientIp(servletRequest);
        try {
            rateLimits.checkLoginAllowed(ip, account);
        } catch (BusinessException e) {
            auditLogger.loginFailure(account, ip, "rate_limited");
            throw e;
        }

        User user = users.findByEmailIgnoreCase(account).orElse(null);
        if (user == null) {
            rateLimits.recordLoginFailure(ip, account);
            auditLogger.loginFailure(account, ip, "unknown_account");
            throw badCredentials();
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            rateLimits.recordLoginFailure(ip, account);
            auditLogger.loginFailure(account, ip, "bad_password");
            throw badCredentials();
        }
        if (user.getStatus() == UserStatus.DISABLED) {
            auditLogger.loginFailure(account, ip, "disabled_user");
            throw new BusinessException(HttpStatus.FORBIDDEN, "USER_DISABLED", "\u8d26\u6237\u5df2\u88ab\u7981\u7528");
        }
        if (!user.isEmailVerified()) {
            auditLogger.loginFailure(account, ip, "email_not_verified");
            throw new BusinessException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED", "\u8bf7\u5148\u5b8c\u6210\u90ae\u7bb1\u9a8c\u8bc1");
        }

        rateLimits.clearLoginFailures(ip, account);
        auditLogger.loginSuccess(account, ip);
        String token = tokenService.createSession(user, servletRequest);
        response.addHeader(HttpHeaders.SET_COOKIE, authCookie(token, properties.tokenTtl()).toString());
        return new LoginResponse(true, UserResponse.from(user));
    }

    @Transactional
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        readToken(request).ifPresent(tokenService::revoke);
        response.addHeader(HttpHeaders.SET_COOKIE, authCookie("", Duration.ZERO).toString());
    }

    private void ensurePasswordConfirmed(String password, String confirm) {
        if (!password.equals(confirm)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PASSWORD_MISMATCH", "\u4e24\u6b21\u8f93\u5165\u7684\u5bc6\u7801\u4e0d\u4e00\u81f4");
        }
    }

    private void ensureStudentIdAvailable(String studentId, User currentUser) {
        if (studentId == null) return;
        users.findByStudentId(studentId)
            .filter(existing -> currentUser == null || !existing.getId().equals(currentUser.getId()))
            .ifPresent(existing -> {
                throw new BusinessException(HttpStatus.CONFLICT, "STUDENT_ID_ALREADY_USED", "\u5b66\u53f7\u5df2\u88ab\u6ce8\u518c");
            });
    }

    private EmailVerificationCode activeVerificationCode(String email, String purpose) {
        Instant now = Instant.now();
        return verificationCodes.findFirstByEmailIgnoreCaseAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(email, purpose)
            .filter(code -> code.getExpiresAt().isAfter(now))
            .orElseThrow(this::invalidVerificationCode);
    }

    private void consumeVerificationCode(EmailVerificationCode verificationCode) {
        Instant now = Instant.now();
        int consumed = verificationCodes.consumeCodeIfActive(verificationCode.getId(), now, now);
        if (consumed != 1) {
            throw invalidVerificationCode();
        }
        verificationCode.setConsumedAt(now);
    }

    private String createVerificationCode(String email, String purpose, HttpServletRequest servletRequest) {
        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        Instant now = Instant.now();

        verificationCodes.consumeActiveCodes(email, purpose, now);

        EmailVerificationCode verificationCode = new EmailVerificationCode();
        verificationCode.setEmail(email);
        verificationCode.setPurpose(purpose);
        verificationCode.setCodeHash(passwordEncoder.encode(code));
        verificationCode.setCreatedAt(now);
        verificationCode.setExpiresAt(now.plus(emailVerificationProperties.codeTtl()));
        verificationCode.setIpAddress(clientIp(servletRequest));
        verificationCodes.save(verificationCode);
        return code;
    }

    private String newFlowCode() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private void sendRegisterVerificationEmail(String email, String code) {
        try {
            emailSender.sendRegisterVerificationCode(email, code, emailVerificationProperties.codeTtl());
        } catch (EmailSendException e) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "EMAIL_SEND_FAILED", "\u9a8c\u8bc1\u7801\u90ae\u4ef6\u53d1\u9001\u5931\u8d25\uff0c\u8bf7\u7a0d\u540e\u91cd\u8bd5");
        }
    }

    private void sendPasswordResetEmail(String email, String code) {
        try {
            emailSender.sendPasswordResetCode(email, code, emailVerificationProperties.codeTtl());
        } catch (EmailSendException e) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "EMAIL_SEND_FAILED", "\u91cd\u7f6e\u5bc6\u7801\u90ae\u4ef6\u53d1\u9001\u5931\u8d25\uff0c\u8bf7\u7a0d\u540e\u91cd\u8bd5");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    // 免后缀登录：输入含 @ 视作完整邮箱；纯用户名先按原样匹配系统账号（如 admin），
    // 匹配不到再补全交大邮箱域名，让学生只输前缀也能登录。
    private String resolveLoginAccount(String account) {
        String value = account.trim().toLowerCase(Locale.ROOT);
        if (value.isEmpty() || value.indexOf('@') >= 0) return value;
        if (users.existsByEmailIgnoreCase(value)) return value;
        return value + "@" + SJTU_EMAIL_DOMAIN;
    }

    private void ensureSjtuEmail(String email) {
        int at = email.lastIndexOf('@');
        if (at < 1 || at == email.length() - 1) {
            throw invalidEmailDomain();
        }

        String domain = email.substring(at + 1);
        if (!SJTU_EMAIL_DOMAIN.equals(domain)) {
            throw invalidEmailDomain();
        }
    }

    private BusinessException invalidEmailDomain() {
        return new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_EMAIL_DOMAIN", "\u8bf7\u4f7f\u7528\u4e0a\u6d77\u4ea4\u901a\u5927\u5b66\u90ae\u7bb1");
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    private BusinessException badCredentials() {
        return new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "\u90ae\u7bb1\u6216\u5bc6\u7801\u9519\u8bef");
    }

    private BusinessException invalidVerificationCode() {
        return new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_VERIFICATION_CODE", "\u9a8c\u8bc1\u7801\u9519\u8bef\u6216\u5df2\u8fc7\u671f");
    }

    private String clientIp(HttpServletRequest request) {
        return clientIpResolver.resolve(request);
    }

    private java.util.Optional<String> readToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return java.util.Optional.empty();
        return Arrays.stream(cookies)
            .filter(cookie -> properties.tokenCookieName().equals(cookie.getName()))
            .map(Cookie::getValue)
            .filter(value -> value != null && !value.isBlank())
            .findFirst();
    }

    private ResponseCookie authCookie(String value, Duration maxAge) {
        return ResponseCookie.from(properties.tokenCookieName(), value)
            .httpOnly(true)
            .secure(properties.cookieSecure())
            .sameSite("Lax")
            .path("/")
            .maxAge(maxAge)
            .build();
    }
}
