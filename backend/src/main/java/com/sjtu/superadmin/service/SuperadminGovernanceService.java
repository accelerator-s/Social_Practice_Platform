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
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 治理台：规则扫描产出的异常标记的展示与处置。
// 处置只做「标记已处理 + 落审计」，禁用账号、下架内容走各自更严的流程。
@Service
public class SuperadminGovernanceService {

    private final GovernanceFlagRepository flags;
    private final PermissionService permissions;
    private final AuditLogService audit;

    public SuperadminGovernanceService(
        GovernanceFlagRepository flags,
        PermissionService permissions,
        AuditLogService audit
    ) {
        this.flags = flags;
        this.permissions = permissions;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public GovernanceResponse list(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.OPS_GOVERN);
        return new GovernanceResponse(
            flags.findBySubjectTypeOrderByDetectedAtDesc(FlagSubjectType.USER).stream()
                .map(GovernanceResponse.FlaggedUser::from)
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
        if (flag.getStatus() == FlagStatus.HANDLED) {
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
}
