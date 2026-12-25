package com.sjtu.superadmin.service;

import com.sjtu.superadmin.domain.AuditLog;
import com.sjtu.superadmin.dto.AuditLogPageResponse;
import com.sjtu.superadmin.repository.AuditLogRepository;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 审计流水的写入与查询。写入不单开事务，跟随业务事务一起提交或回滚。
@Service
public class AuditLogService {

    public static final String SYSTEM_ACTOR = "系统";

    private final AuditLogRepository logs;
    private final PermissionService permissions;

    public AuditLogService(AuditLogRepository logs, PermissionService permissions) {
        this.logs = logs;
        this.permissions = permissions;
    }

    public void record(
        Long actorId,
        String actorName,
        String action,
        String targetType,
        String targetId,
        String targetLabel,
        String ip
    ) {
        record(actorId, actorName, action, targetType, targetId, targetLabel, ip, null);
    }

    public void record(
        Long actorId,
        String actorName,
        String action,
        String targetType,
        String targetId,
        String targetLabel,
        String ip,
        String detail
    ) {
        AuditLog log = new AuditLog();
        log.setActorId(actorId);
        log.setActorName(truncate(actorName, 80));
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(truncate(targetId, 64));
        log.setTargetLabel(truncate(targetLabel, 200));
        log.setIp(truncate(ip, 64));
        log.setDetail(truncate(detail, 500));
        logs.save(log);
    }

    @Transactional(readOnly = true)
    public AuditLogPageResponse page(
        AuthenticatedUser currentUser, String action, Long targetUserId, String query, int page, int size
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.OPS_AUDIT_READ);
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PAGE", "分页参数不合法");
        }
        if ((action != null && action.length() > 64) || (query != null && query.length() > 160)
            || (targetUserId != null && targetUserId < 1)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_QUERY", "日志筛选条件不合法");
        }
        Page<AuditLog> result = logs.search(
            action == null || action.isBlank() ? null : action.strip(),
            targetUserId == null ? null : targetUserId.toString(),
            query == null || query.isBlank() ? null : query.strip(),
            PageRequest.of(page, size)
        );
        return new AuditLogPageResponse(
            result.getContent().stream().map(AuditLogPageResponse.AuditLogItem::from).toList(),
            result.getTotalElements(),
            result.getNumber(),
            result.getSize(),
            result.getTotalPages()
        );
    }

    private static String truncate(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }
}
