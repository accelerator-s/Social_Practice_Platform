package com.sjtu.superadmin.service;

import com.sjtu.superadmin.domain.FlagStatus;
import com.sjtu.superadmin.domain.FlagSubjectType;
import com.sjtu.superadmin.domain.GovernanceFlag;
import com.sjtu.superadmin.dto.GovernanceDisposeResponse;
import com.sjtu.superadmin.dto.GovernanceResponse;
import com.sjtu.superadmin.repository.GovernanceFlagRepository;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import com.sjtu.support.security.SecurityRateLimitRepository;
import com.sjtu.user.domain.User;
import com.sjtu.user.repository.UserRepository;
import com.sjtu.superadmin.dto.UserStatusUpdateRequest;
import java.time.Instant;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 治理台：展示规则标记，并对用户提供解锁、规则白名单和禁用等明确动作。
@Service
public class SuperadminGovernanceService {

    private static final String LOGIN_LOCK_RULE = "user.login-locked";
    private static final String LOGIN_RATE_PREFIX = "login:email:";

    private final GovernanceFlagRepository flags;
    private final PermissionService permissions;
    private final AuditLogService audit;
    private final SecurityRateLimitRepository rateLimits;
    private final UserRepository users;
    private final SuperadminUserService userService;

    public SuperadminGovernanceService(
        GovernanceFlagRepository flags,
        PermissionService permissions,
        AuditLogService audit,
        SecurityRateLimitRepository rateLimits,
        UserRepository users,
        SuperadminUserService userService
    ) {
        this.flags = flags;
        this.permissions = permissions;
        this.audit = audit;
        this.rateLimits = rateLimits;
        this.users = users;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public GovernanceResponse list(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.OPS_GOVERN);
        return new GovernanceResponse(
            flags.findBySubjectTypeOrderByDetectedAtDesc(FlagSubjectType.USER).stream()
                .map(flag -> GovernanceResponse.FlaggedUser.from(
                    flag, users.findById(flag.getSubjectId()).orElse(null), unlockAvailable(flag)))
                .toList(),
            flags.findBySubjectTypeOrderByDetectedAtDesc(FlagSubjectType.CONTENT).stream()
                .map(GovernanceResponse.FlaggedContent::from)
                .toList()
        );
    }

    @Transactional
    public GovernanceDisposeResponse dispose(AuthenticatedUser currentUser, Long flagId, String ip) {
        permissions.requirePermission(currentUser, PermissionKeys.OPS_GOVERN);
        GovernanceFlag flag = flags.findByIdForUpdate(flagId)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "FLAG_NOT_FOUND", "治理标记不存在"));
        if (flag.getStatus() != FlagStatus.ACTIVE) {
            throw new BusinessException(HttpStatus.CONFLICT, "FLAG_ALREADY_HANDLED", "该标记已处置");
        }
        flag.setStatus(FlagStatus.HANDLED);
        flag.setHandledAt(Instant.now());
        flag.setHandledBy(currentUser.id());
        audit.record(
            currentUser.id(),
            currentUser.user().getName(),
            flag.getSubjectType() == FlagSubjectType.USER
                ? "governance.dispose-user"
                : "governance.dispose-content",
            flag.getSubjectType().apiValue(),
            String.valueOf(flag.getSubjectId()),
            flag.getSubjectLabel(),
            ip
        );
        return GovernanceDisposeResponse.from(flag);
    }

    @Transactional
    public GovernanceDisposeResponse unlockLogin(AuthenticatedUser currentUser, Long flagId, String ip) {
        permissions.requirePermission(currentUser, PermissionKeys.OPS_GOVERN);
        GovernanceFlag flag = flags.findByIdForUpdate(flagId)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "FLAG_NOT_FOUND", "治理标记不存在"));
        if (flag.getSubjectType() != FlagSubjectType.USER || !LOGIN_LOCK_RULE.equals(flag.getRuleKey())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "FLAG_NOT_UNLOCKABLE", "该标记不支持解封");
        }
        User user = users.findById(flag.getSubjectId())
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "用户不存在"));
        String rateKey = LOGIN_RATE_PREFIX + user.getEmail().toLowerCase(Locale.ROOT);
        if (rateLimits.deleteActiveLock(rateKey, Instant.now()) == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "LOGIN_NOT_LOCKED", "登录锁定已解除或过期");
        }
        if (flag.getStatus() != FlagStatus.ALLOWLISTED) {
            flag.setStatus(FlagStatus.HANDLED);
            flag.setHandledAt(Instant.now());
            flag.setHandledBy(currentUser.id());
        }
        audit.record(currentUser.id(), currentUser.user().getName(), "login-lock.unlock",
            "user", String.valueOf(user.getId()), "从治理台快捷解封 " + user.getEmail(), ip);
        return GovernanceDisposeResponse.from(flag);
    }

    @Transactional
    public GovernanceDisposeResponse allowlist(AuthenticatedUser currentUser, Long flagId, String ip) {
        permissions.requirePermission(currentUser, PermissionKeys.OPS_GOVERN);
        GovernanceFlag flag = lockUserFlag(flagId);
        flag.setStatus(FlagStatus.ALLOWLISTED);
        flag.setHandledAt(Instant.now());
        flag.setHandledBy(currentUser.id());
        audit.record(currentUser.id(), currentUser.user().getName(), "governance.allowlist-user",
            "user", String.valueOf(flag.getSubjectId()), flag.getSubjectLabel(), ip);
        return GovernanceDisposeResponse.from(flag);
    }

    @Transactional
    public GovernanceDisposeResponse removeAllowlist(AuthenticatedUser currentUser, Long flagId, String ip) {
        permissions.requirePermission(currentUser, PermissionKeys.OPS_GOVERN);
        GovernanceFlag flag = lockUserFlag(flagId);
        if (flag.getStatus() != FlagStatus.ALLOWLISTED) {
            throw new BusinessException(HttpStatus.CONFLICT, "FLAG_NOT_ALLOWLISTED", "该用户不在此规则白名单中");
        }
        flag.setStatus(FlagStatus.HANDLED);
        flag.setHandledAt(Instant.now());
        flag.setHandledBy(currentUser.id());
        audit.record(currentUser.id(), currentUser.user().getName(), "governance.remove-allowlist-user",
            "user", String.valueOf(flag.getSubjectId()), flag.getSubjectLabel(), ip);
        return GovernanceDisposeResponse.from(flag);
    }

    @Transactional
    public GovernanceDisposeResponse disableUser(AuthenticatedUser currentUser, Long flagId, String ip) {
        permissions.requirePermission(currentUser, PermissionKeys.OPS_GOVERN);
        GovernanceFlag flag = lockUserFlag(flagId);
        String reason = "治理台禁用：" + flag.getReason();
        userService.updateStatus(currentUser, flag.getSubjectId(),
            new UserStatusUpdateRequest("disabled", reason.substring(0, Math.min(200, reason.length()))), ip);
        if (flag.getStatus() != FlagStatus.ALLOWLISTED) {
            flag.setStatus(FlagStatus.HANDLED);
            flag.setHandledAt(Instant.now());
            flag.setHandledBy(currentUser.id());
        }
        return GovernanceDisposeResponse.from(flag);
    }

    private GovernanceFlag lockUserFlag(Long flagId) {
        GovernanceFlag flag = flags.findByIdForUpdate(flagId)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "FLAG_NOT_FOUND", "治理标记不存在"));
        if (flag.getSubjectType() != FlagSubjectType.USER) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "FLAG_NOT_USER", "该标记不属于用户");
        }
        return flag;
    }

    private boolean unlockAvailable(GovernanceFlag flag) {
        if (!LOGIN_LOCK_RULE.equals(flag.getRuleKey())) return false;
        return users.findById(flag.getSubjectId())
            .flatMap(user -> rateLimits.findByRateKey(LOGIN_RATE_PREFIX + user.getEmail().toLowerCase(Locale.ROOT)))
            .filter(limit -> limit.getLockedUntil() != null && limit.getLockedUntil().isAfter(Instant.now()))
            .isPresent();
    }
}
