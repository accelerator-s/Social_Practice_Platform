package com.sjtu.auth.service;

import com.sjtu.auth.domain.EmailVerificationCode;
import com.sjtu.auth.dto.LoginRequest;
import com.sjtu.auth.dto.LoginResponse;
import com.sjtu.auth.dto.RegisterRequest;
import com.sjtu.auth.dto.RegisterResponse;
import com.sjtu.auth.dto.VerifyEmailRequest;
import com.sjtu.auth.dto.VerifyEmailResponse;
import com.sjtu.auth.repository.EmailVerificationCodeRepository;
import com.sjtu.support.config.EmailVerificationProperties;
import com.sjtu.support.email.EmailSendException;
import com.sjtu.support.email.EmailSender;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthProperties;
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
    private final TokenService tokenService;
    private final AuthProperties properties;
    private final EmailVerificationProperties emailVerificationProperties;
    private final EmailSender emailSender;
    private final SecureRandom random = new SecureRandom();

    public AuthService(
        UserRepository users,
        EmailVerificationCodeRepository verificationCodes,
        PasswordEncoder passwordEncoder,
        TokenService tokenService,
        AuthProperties properties,
        EmailVerificationProperties emailVerificationProperties,
        EmailSender emailSender
    ) {
        this.users = users;
        this.verificationCodes = verificationCodes;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.properties = properties;
        this.emailVerificationProperties = emailVerificationProperties;
        this.emailSender = emailSender;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request, HttpServletRequest servletRequest) {
        if (!request.password().equals(request.confirm())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PASSWORD_MISMATCH", "两次输入的密码不一致");
        }

        String email = normalizeEmail(request.email());
        ensureSjtuEmail(email);
        String studentId = normalizeOptional(request.studentId());
        if (users.existsByEmailIgnoreCase(email)) {
            throw new BusinessException(HttpStatus.CONFLICT, "EMAIL_ALREADY_USED", "邮箱已被注册");
        }
        if (studentId != null && users.existsByStudentId(studentId)) {
            throw new BusinessException(HttpStatus.CONFLICT, "STUDENT_ID_ALREADY_USED", "学号已被注册");
        }

        User user = new User();
        user.setName(request.name().trim());
        user.setStudentId(studentId);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.STUDENT);
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(false);
        users.save(user);

        String code = createVerificationCode(email, servletRequest);
        sendVerificationEmail(email, code);
        return RegisterResponse.success(email, emailVerificationProperties.devCodeResponse() ? code : null);
    }

    @Transactional
    public VerifyEmailResponse verifyEmail(VerifyEmailRequest request) {
        String email = normalizeEmail(request.email());
        User user = users.findByEmailIgnoreCase(email).orElseThrow(this::invalidVerificationCode);
        if (user.isEmailVerified()) return VerifyEmailResponse.success();

        Instant now = Instant.now();
        EmailVerificationCode verificationCode = verificationCodes
            .findFirstByEmailIgnoreCaseAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(
                email,
                EmailVerificationCode.PURPOSE_REGISTER
            )
            .filter(code -> code.getExpiresAt().isAfter(now))
            .orElseThrow(this::invalidVerificationCode);

        if (!passwordEncoder.matches(request.code(), verificationCode.getCodeHash())) {
            throw invalidVerificationCode();
        }

        verificationCode.setConsumedAt(now);
        user.setEmailVerified(true);
        return VerifyEmailResponse.success();
    }

    @Transactional
    public LoginResponse login(LoginRequest request, HttpServletRequest servletRequest, HttpServletResponse response) {
        User user = users.findByEmailIgnoreCase(request.account())
            .orElseThrow(this::badCredentials);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw badCredentials();
        }
        if (user.getStatus() == UserStatus.DISABLED) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "USER_DISABLED", "账户已被禁用");
        }

        String token = tokenService.createSession(user, servletRequest);
        response.addHeader(HttpHeaders.SET_COOKIE, authCookie(token, properties.tokenTtl()).toString());
        return new LoginResponse(true, UserResponse.from(user));
    }

    @Transactional
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        readToken(request).ifPresent(tokenService::revoke);
        response.addHeader(HttpHeaders.SET_COOKIE, authCookie("", Duration.ZERO).toString());
    }

    private String createVerificationCode(String email, HttpServletRequest servletRequest) {
        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        Instant now = Instant.now();

        EmailVerificationCode verificationCode = new EmailVerificationCode();
        verificationCode.setEmail(email);
        verificationCode.setPurpose(EmailVerificationCode.PURPOSE_REGISTER);
        verificationCode.setCodeHash(passwordEncoder.encode(code));
        verificationCode.setCreatedAt(now);
        verificationCode.setExpiresAt(now.plus(emailVerificationProperties.codeTtl()));
        verificationCode.setIpAddress(servletRequest.getRemoteAddr());
        verificationCodes.save(verificationCode);
        return code;
    }

    private void sendVerificationEmail(String email, String code) {
        try {
            emailSender.sendRegisterVerificationCode(email, code, emailVerificationProperties.codeTtl());
        } catch (EmailSendException e) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "EMAIL_SEND_FAILED", "验证码邮件发送失败，请稍后重试");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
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
        return new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_EMAIL_DOMAIN", "请使用上海交通大学邮箱");
    }
    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    private BusinessException badCredentials() {
        return new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "邮箱或密码错误");
    }

    private BusinessException invalidVerificationCode() {
        return new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_VERIFICATION_CODE", "验证码错误或已过期");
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