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
    private final AuditLogService audit;

    public SuperadminUserService(
        UserRepository users,
        PermissionService permissions,
        TokenService tokens,
        NotificationService notifications,
        AuditLogService audit
    ) {
        this.users = users;
        this.permissions = permissions;
        this.tokens = tokens;
        this.notifications = notifications;
        this.audit = audit;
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
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw badRequest("INVALID_PAGE", "分页参数不合法");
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
        UserStatusUpdateRequest request,
        String ip
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.ACCOUNT_MANAGE_ANY);
        User target = findUserForUpdate(userId);
        if (currentUser.id().equals(userId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "CANNOT_DISABLE_SELF",
                "不能修改当前超级管理员的账号状态");
        }
        if (target.getRole() == Role.SUPERADMIN) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "CANNOT_DISABLE_SUPERADMIN",
                "不能修改超级管理员的账号状态");
        }

        UserStatus next = parseRequiredStatus(request.status());
        String reason = normalizeReason(request.reason());
        if (next == UserStatus.DISABLED && (reason == null || reason.length() < 5)) {
            throw badRequest("STATUS_REASON_REQUIRED", "禁用账号时请填写 5 至 200 字的原因");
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
            audit.record(
                currentUser.id(),
                currentUser.user().getName(),
                next == UserStatus.DISABLED ? "user.disable" : "user.enable",
                "user",
                String.valueOf(target.getId()),
                target.getName(),
                ip,
                next == UserStatus.DISABLED ? reason : null
            );
        }
        return SuperadminUserDetailResponse.from(target);
    }

    private User findUser(Long userId) {
        return users.findById(userId)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "用户不存在"));
    }

    private User findUserForUpdate(Long userId) {
        return users.findByIdForUpdate(userId)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "用户不存在"));
    }

    private Role parseRole(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Role.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw badRequest("INVALID_ROLE", "用户角色不合法");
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
            throw badRequest("INVALID_STATUS", "账号状态不合法");
        }
    }

    private String normalizeQuery(String value) {
        if (value == null || value.isBlank()) return null;
        String query = value.trim();
        if (query.length() > 160) throw badRequest("INVALID_QUERY", "搜索内容过长");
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
