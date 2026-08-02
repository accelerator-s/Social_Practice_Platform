package com.sjtu.superadmin.service;

import com.sjtu.support.exception.BusinessException;
import java.util.Set;
import java.util.function.Supplier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 上传接口的异常操作记录：包裹上传调用，命中被拒错误码时落一条 upload.rejected 审计后原样重抛。
 * 告警规则按该审计计数评估。只记用户侧被拒（非法内容 / 超限 / 限流 / 处理繁忙），
 * 服务端保存失败走全局错误率指标，不在此列。审计写入用独立事务，避免随业务回滚丢失。
 */
@Service
public class UploadAnomalyRecorder {

    public static final String ACTION = "upload.rejected";

    private static final Set<String> REJECT_CODES = Set.of(
        "INVALID_AVATAR", "AVATAR_TOO_LARGE", "AVATAR_PROCESSING_BUSY", "AVATAR_RATE_LIMITED",
        "INVALID_PROJECT_COVER", "PROJECT_COVER_TOO_LARGE",
        "PROJECT_COVER_PROCESSING_BUSY", "PROJECT_COVER_RATE_LIMITED",
        "INVALID_CONTENT_IMAGE", "CONTENT_IMAGE_TOO_LARGE",
        "CONTENT_IMAGE_PROCESSING_BUSY", "CONTENT_IMAGE_RATE_LIMITED",
        "INVALID_OUTCOME_FILE", "OUTCOME_FILE_TOO_LARGE",
        "OUTCOME_IMAGE_PROCESSING_BUSY", "OUTCOME_UPLOAD_RATE_LIMITED"
    );

    private final AuditLogService audit;
    private final TransactionTemplate requiresNew;

    public UploadAnomalyRecorder(AuditLogService audit, PlatformTransactionManager transactionManager) {
        this.audit = audit;
        this.requiresNew = new TransactionTemplate(transactionManager);
        this.requiresNew.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** kind 取 avatar / project-cover / content-image / outcome，落到审计的 targetId 上。 */
    public <T> T guard(String kind, Long userId, String userName, String ip, Supplier<T> action) {
        try {
            return action.get();
        } catch (BusinessException exception) {
            if (REJECT_CODES.contains(exception.error())) {
                recordRejected(kind, userId, userName, ip, exception.error());
            }
            throw exception;
        }
    }

    private void recordRejected(String kind, Long userId, String userName, String ip, String errorCode) {
        try {
            requiresNew.executeWithoutResult(status ->
                audit.record(userId, userName, ACTION, "upload", kind, null, ip, errorCode)
            );
        } catch (RuntimeException ignored) {
            // 记录失败不影响把原始错误返回给用户。
        }
    }
}
