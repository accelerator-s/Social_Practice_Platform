package com.sjtu.superadmin.dto;

import com.sjtu.superadmin.domain.AuditLog;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public record AuditLogPageResponse(
    List<AuditLogItem> items,
    long totalElements,
    int page,
    int size,
    int totalPages
) {

    public record AuditLogItem(
        Long id, String actor, String action, String target, String at, String ip,
        String actorId, String targetType, String targetId, String detail
    ) {

        private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
        private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

        public static AuditLogItem from(AuditLog log) {
            return new AuditLogItem(
                log.getId(),
                log.getActorName(),
                log.getAction(),
                targetText(log),
                FORMAT.format(log.getCreatedAt().atZone(ZONE)),
                log.getIp(),
                log.getActorId() == null ? null : log.getActorId().toString(),
                log.getTargetType(),
                log.getTargetId(),
                log.getDetail()
            );
        }

        private static String targetText(AuditLog log) {
            if (log.getTargetLabel() != null && !log.getTargetLabel().isBlank()) return log.getTargetLabel();
            if (log.getTargetId() != null) return log.getTargetType() + "#" + log.getTargetId();
            return log.getTargetType();
        }
    }
}
