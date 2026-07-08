package com.sjtu.account.service;

import com.sjtu.account.dto.AccountPasswordUpdateRequest;
import com.sjtu.account.dto.AccountStatsResponse;
import com.sjtu.auth.dto.OkResponse;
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
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    private final PermissionService permissions;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicyService passwordPolicy;
    private final RateLimitService rateLimits;
    private final TokenService tokenService;
    private final AuthProperties authProperties;

    public AccountService(
        PermissionService permissions,
        UserRepository users,
        PasswordEncoder passwordEncoder,
        PasswordPolicyService passwordPolicy,
        RateLimitService rateLimits,
        TokenService tokenService,
        AuthProperties authProperties
    ) {
        this.permissions = permissions;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicy = passwordPolicy;
        this.rateLimits = rateLimits;
        this.tokenService = tokenService;
        this.authProperties = authProperties;
    }

    public UserResponse currentUser(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.ACCOUNT_READ_SELF);
        return UserResponse.from(currentUser.user());
    }

    public AccountStatsResponse stats(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.ACCOUNT_READ_SELF);
        return AccountStatsResponse.empty();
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

        User user = users.findById(currentUser.id())
            .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "\u8bf7\u5148\u767b\u5f55"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            rateLimits.recordPasswordChangeFailure(ip, user.getId());
            throw new BusinessException(HttpStatus.BAD_REQUEST, "CURRENT_PASSWORD_INVALID", "\u5f53\u524d\u5bc6\u7801\u9519\u8bef");
        }

        ensurePasswordConfirmed(request.password(), request.confirm());
        passwordPolicy.validateForRegistration(request.password());

        user.setPasswordHash(passwordEncoder.encode(request.password()));
        rateLimits.clearPasswordChangeFailures(ip, user.getId());
        tokenService.revokeOtherUserSessions(user.getId(), readToken(servletRequest).orElse(null));
        return OkResponse.success();
    }

    private void ensurePasswordConfirmed(String password, String confirm) {
        if (!password.equals(confirm)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PASSWORD_MISMATCH", "\u4e24\u6b21\u8f93\u5165\u7684\u5bc6\u7801\u4e0d\u4e00\u81f4");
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