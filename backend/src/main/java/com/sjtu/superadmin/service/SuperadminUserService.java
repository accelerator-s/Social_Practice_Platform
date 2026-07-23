package com.sjtu.superadmin.service;

import com.sjtu.superadmin.dto.SuperadminUserDetailResponse;
import com.sjtu.superadmin.dto.SuperadminUserPageResponse;
import com.sjtu.superadmin.dto.SuperadminUserSummaryResponse;
import com.sjtu.superadmin.dto.UserStatusUpdateRequest;
import com.sjtu.notification.domain.NotificationType;
import com.sjtu.notification.service.NotificationService;
import com.sjtu.notification.service.NotificationTemplates;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import com.sjtu.support.security.TokenService;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import com.sjtu.user.domain.UserStatus;
import com.sjtu.user.repository.UserRepository;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SuperadminUserService {

    private final UserRepository users;
    private final PermissionService permissions;
    private final TokenService tokens;
    private final NotificationService notifications;

    public SuperadminUserService(
        UserRepository users,
        PermissionService permissions,
        TokenService tokens,
        NotificationService notifications
    ) {
        this.users = users;
        this.permissions = permissions;
        this.tokens = tokens;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public SuperadminUserPageResponse list(
        AuthenticatedUser currentUser,
        String query,
        String roleValue,
        String statusValue,
        int page,
        int size
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.ACCOUNT_READ_ANY);
        if (page < 0 || size < 1 || size > 100) {
            throw badRequest("INVALID_PAGE", "\u5206\u9875\u53c2\u6570\u4e0d\u5408\u6cd5");
        }
        Page<User> result = users.search(
            normalizeQuery(query),
            parseRole(roleValue),
            parseStatus(statusValue),
            PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"))
        );
        return new SuperadminUserPageResponse(
            result.getContent().stream().map(SuperadminUserSummaryResponse::from).toList(),
            result.getTotalElements(),
            result.getNumber(),
            result.getSize(),
            result.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public SuperadminUserDetailResponse detail(AuthenticatedUser currentUser, Long userId) {
        permissions.requirePermission(currentUser, PermissionKeys.ACCOUNT_READ_ANY);
        return SuperadminUserDetailResponse.from(findUser(userId));
    }

    @Transactional
    public SuperadminUserDetailResponse updateStatus(
        AuthenticatedUser currentUser,
        Long userId,
        UserStatusUpdateRequest request
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.ACCOUNT_MANAGE_ANY);
        User target = findUserForUpdate(userId);
        if (currentUser.id().equals(userId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "CANNOT_DISABLE_SELF",
                "\u4e0d\u80fd\u4fee\u6539\u5f53\u524d\u8d85\u7ea7\u7ba1\u7406\u5458\u7684\u8d26\u53f7\u72b6\u6001");
        }
        if (target.getRole() == Role.SUPERADMIN) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "CANNOT_DISABLE_SUPERADMIN",
                "\u4e0d\u80fd\u4fee\u6539\u8d85\u7ea7\u7ba1\u7406\u5458\u7684\u8d26\u53f7\u72b6\u6001");
        }

        UserStatus next = parseRequiredStatus(request.status());
        String reason = normalizeReason(request.reason());
        if (next == UserStatus.DISABLED && (reason == null || reason.length() < 5)) {
            throw badRequest("STATUS_REASON_REQUIRED", "\u7981\u7528\u8d26\u53f7\u65f6\u8bf7\u586b\u5199 5 \u81f3 200 \u5b57\u7684\u539f\u56e0");
        }

        if (target.getStatus() != next) {
            target.setStatus(next);
            target.setStatusReason(next == UserStatus.DISABLED ? reason : null);
            target.setStatusChangedAt(Instant.now());
            target.setStatusChangedBy(currentUser.id());
            if (next == UserStatus.DISABLED) tokens.revokeUserSessions(target.getId());
            notifications.create(
                target.getId(),
                NotificationType.ACCOUNT,
                next == UserStatus.DISABLED
                    ? NotificationTemplates.ACCOUNT_DISABLED
                    : NotificationTemplates.ACCOUNT_ENABLED,
                next == UserStatus.DISABLED ? Map.of("reason", reason) : Map.of(),
                "account",
                target.getId(),
                "account-status:" + target.getId() + ":" + target.getStatusChangedAt()
            );
        }
        return SuperadminUserDetailResponse.from(target);
    }

    private User findUser(Long userId) {
        return users.findById(userId)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "\u7528\u6237\u4e0d\u5b58\u5728"));
    }

    private User findUserForUpdate(Long userId) {
        return users.findByIdForUpdate(userId)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "\u7528\u6237\u4e0d\u5b58\u5728"));
    }

    private Role parseRole(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Role.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw badRequest("INVALID_ROLE", "\u7528\u6237\u89d2\u8272\u4e0d\u5408\u6cd5");
        }
    }

    private UserStatus parseStatus(String value) {
        if (value == null || value.isBlank()) return null;
        return parseRequiredStatus(value);
    }

    private UserStatus parseRequiredStatus(String value) {
        try {
            return UserStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException e) {
            throw badRequest("INVALID_STATUS", "\u8d26\u53f7\u72b6\u6001\u4e0d\u5408\u6cd5");
        }
    }

    private String normalizeQuery(String value) {
        if (value == null || value.isBlank()) return null;
        String query = value.trim();
        if (query.length() > 160) throw badRequest("INVALID_QUERY", "\u641c\u7d22\u5185\u5bb9\u8fc7\u957f");
        return query;
    }

    private String normalizeReason(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    private BusinessException badRequest(String code, String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, code, message);
    }
}
