package com.sjtu.account.service;

import com.sjtu.account.dto.AccountPasswordUpdateRequest;
import com.sjtu.account.dto.AccountProfileUpdateRequest;
import com.sjtu.account.dto.AccountStatsResponse;
import com.sjtu.account.dto.AccountSetupRequest;
import com.sjtu.account.dto.AccountSetupPreviewResponse;
import com.sjtu.auth.dto.OkResponse;
import com.sjtu.notification.service.NotificationService;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthProperties;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PasswordPolicyService;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import com.sjtu.support.security.RateLimitService;
import com.sjtu.support.security.TokenService;
import com.sjtu.user.domain.User;
import com.sjtu.user.dto.UserResponse;
import com.sjtu.user.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.Duration;
import java.util.Base64;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AccountService {

    private final PermissionService permissions;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicyService passwordPolicy;
    private final RateLimitService rateLimits;
    private final TokenService tokenService;
    private final AuthProperties authProperties;
    private final AvatarStorageService avatarStorage;
    private final NotificationService notifications;
    private final SecureRandom secureRandom = new SecureRandom();

    public AccountService(
        PermissionService permissions,
        UserRepository users,
        PasswordEncoder passwordEncoder,
        PasswordPolicyService passwordPolicy,
        RateLimitService rateLimits,
        TokenService tokenService,
        AuthProperties authProperties,
        AvatarStorageService avatarStorage,
        NotificationService notifications
    ) {
        this.permissions = permissions;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicy = passwordPolicy;
        this.rateLimits = rateLimits;
        this.tokenService = tokenService;
        this.authProperties = authProperties;
        this.avatarStorage = avatarStorage;
        this.notifications = notifications;
    }

    public UserResponse currentUser(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.ACCOUNT_READ_SELF);
        return UserResponse.from(currentUser.user());
    }

    public AccountStatsResponse stats(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.ACCOUNT_READ_SELF);
        return new AccountStatsResponse(0, 0, 0, notifications.unreadCount(currentUser.id()));
    }

    @Transactional
    public String issueProfileSetup(User user) {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String secret = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String code = user.getId() + "." + secret;
        user.setProfileSetupTokenHash(passwordEncoder.encode(code));
        user.setProfileSetupExpiresAt(Instant.now().plus(Duration.ofMinutes(20)));
        user.setProfileSetupCompletedAt(null);
        return code;
    }

    @Transactional(readOnly = true)
    public AccountSetupPreviewResponse setupPreview(String code, HttpServletRequest servletRequest) {
        rateLimits.checkProfileSetupPreviewAllowed(servletRequest.getRemoteAddr());
        User user = findSetupUser(code);
        return new AccountSetupPreviewResponse(user.getName(), user.getEmail());
    }

    @Transactional
    public UserResponse completeSetup(
        String code,
        AccountSetupRequest request,
        MultipartFile avatar,
        HttpServletRequest servletRequest
    ) {
        rateLimits.checkProfileSetupCompleteAllowed(servletRequest.getRemoteAddr());
        User user = findSetupUser(code);
        String name = normalizeField(request.name(), 80);
        if (name == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "NAME_REQUIRED", "请输入姓名");
        }
        String studentId = normalizeField(request.studentId(), 32);
        if (studentId != null && users.findByStudentId(studentId).filter(found -> !found.getId().equals(user.getId())).isPresent()) {
            throw new BusinessException(HttpStatus.CONFLICT, "STUDENT_ID_ALREADY_USED", "学号已被使用");
        }
        if (studentId != null) user.setStudentId(studentId);
        user.setName(name);
        user.setPhone(normalizeField(request.phone(), 32));
        user.setCollege(normalizeField(request.college(), 120));
        user.setGradeLabel(normalizeField(request.grade(), 40));
        user.setBio(normalizeField(request.bio(), 500));
        if (avatar != null && !avatar.isEmpty()) {
            user.setAvatarUrl(avatarStorage.store(user.getId(), avatar));
        }
        user.setProfileSetupCompletedAt(Instant.now());
        user.setProfileSetupTokenHash(null);
        user.setProfileSetupExpiresAt(null);
        return UserResponse.from(user);
    }

    private User findSetupUser(String code) {
        if (code == null || code.isBlank()) throw invalidSetupCode();
        int separator = code.indexOf('.');
        if (separator < 1) throw invalidSetupCode();
        Long userId;
        try {
            userId = Long.valueOf(code.substring(0, separator));
        } catch (NumberFormatException e) {
            throw invalidSetupCode();
        }
        User user = users.findById(userId).orElseThrow(this::invalidSetupCode);
        if (user.getProfileSetupTokenHash() == null
            || user.getProfileSetupCompletedAt() != null
            || user.getProfileSetupExpiresAt() == null
            || !user.getProfileSetupExpiresAt().isAfter(Instant.now())
            || !passwordEncoder.matches(code, user.getProfileSetupTokenHash())) {
            throw invalidSetupCode();
        }
        return user;
    }

    private BusinessException invalidSetupCode() {
        return new BusinessException(HttpStatus.FORBIDDEN, "PROFILE_SETUP_INVALID", "资料设置链接已失效");
    }

    @Transactional
    public UserResponse updateProfile(AuthenticatedUser currentUser, AccountProfileUpdateRequest request) {
        permissions.requirePermission(currentUser, PermissionKeys.ACCOUNT_UPDATE_SELF);
        User user = findSelf(currentUser);
        user.setPhone(normalizeField(request.phone(), 32));
        user.setCollege(normalizeField(request.college(), 120));
        user.setGradeLabel(normalizeField(request.grade(), 40));
        user.setBio(normalizeField(request.bio(), 500));
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateProfileField(AuthenticatedUser currentUser, String field, String value) {
        permissions.requirePermission(currentUser, PermissionKeys.ACCOUNT_UPDATE_SELF);
        User user = findSelf(currentUser);
        switch (field) {
            case "name" -> {
                String name = normalizeField(value, 80);
                if (name == null) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "NAME_REQUIRED", "请输入姓名");
                }
                user.setName(name);
            }
            case "studentId" -> {
                if (user.getStudentId() != null) {
                    throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "STUDENT_ID_ALREADY_SET",
                        "学号设置后不能再修改"
                    );
                }
                String studentId = normalizeField(value, 32);
                if (studentId == null) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "STUDENT_ID_REQUIRED", "请输入学号");
                }
                if (users.existsByStudentId(studentId)) {
                    throw new BusinessException(HttpStatus.CONFLICT, "STUDENT_ID_ALREADY_USED", "学号已被使用");
                }
                user.setStudentId(studentId);
            }
            case "phone" -> user.setPhone(normalizeField(value, 32));
            case "college" -> user.setCollege(normalizeField(value, 120));
            case "grade" -> user.setGradeLabel(normalizeField(value, 40));
            case "bio" -> user.setBio(normalizeField(value, 500));
            default -> throw new BusinessException(
                HttpStatus.BAD_REQUEST,
                "INVALID_PROFILE_FIELD",
                "不支持修改该资料字段"
            );
        }
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateAvatar(
        AuthenticatedUser currentUser,
        MultipartFile file,
        HttpServletRequest servletRequest
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.ACCOUNT_UPDATE_SELF);
        rateLimits.checkAvatarUploadAllowed(servletRequest.getRemoteAddr(), currentUser.id());
        User user = findSelf(currentUser);
        String previousUrl = user.getAvatarUrl();
        user.setAvatarUrl(avatarStorage.store(user.getId(), file));
        avatarStorage.delete(previousUrl);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse removeAvatar(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.ACCOUNT_UPDATE_SELF);
        User user = findSelf(currentUser);
        avatarStorage.delete(user.getAvatarUrl());
        user.setAvatarUrl(null);
        return UserResponse.from(user);
    }

    @Transactional
    public OkResponse updatePassword(
        AuthenticatedUser currentUser,
        AccountPasswordUpdateRequest request,
        HttpServletRequest servletRequest
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.ACCOUNT_UPDATE_SELF);
        String ip = servletRequest.getRemoteAddr();
        rateLimits.checkPasswordChangeAllowed(ip, currentUser.id());

        User user = findSelf(currentUser);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            rateLimits.recordPasswordChangeFailure(ip, user.getId());
            throw new BusinessException(HttpStatus.BAD_REQUEST, "CURRENT_PASSWORD_INVALID", "当前密码错误");
        }

        ensurePasswordConfirmed(request.password(), request.confirm());
        passwordPolicy.validateForRegistration(request.password());

        user.setPasswordHash(passwordEncoder.encode(request.password()));
        rateLimits.clearPasswordChangeFailures(ip, user.getId());
        tokenService.revokeOtherUserSessions(user.getId(), readToken(servletRequest).orElse(null));
        return OkResponse.success();
    }

    private User findSelf(AuthenticatedUser currentUser) {
        return users.findById(currentUser.id())
            .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "请先登录"));
    }

    // 资料字段统一 trim、空串归 null，超出列长度直接拒绝而非静默截断。
    private String normalizeField(String value, int maxLength) {
        if (value == null) return null;
        String trimmed = value.trim();
        if (trimmed.isEmpty()) return null;
        if (trimmed.length() > maxLength) {
            throw new BusinessException(
                HttpStatus.BAD_REQUEST,
                "INVALID_PROFILE",
                "资料内容超出长度限制"
            );
        }
        return trimmed;
    }

    private void ensurePasswordConfirmed(String password, String confirm) {
        if (!password.equals(confirm)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PASSWORD_MISMATCH", "两次输入的密码不一致");
        }
    }

    private java.util.Optional<String> readToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return java.util.Optional.empty();
        return Arrays.stream(cookies)
            .filter(cookie -> authProperties.tokenCookieName().equals(cookie.getName()))
            .map(Cookie::getValue)
            .filter(value -> value != null && !value.isBlank())
            .findFirst();
    }
}
