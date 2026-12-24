package com.sjtu.notification.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sjtu.auth.dto.OkResponse;
import com.sjtu.notification.domain.Notification;
import com.sjtu.notification.domain.NotificationType;
import com.sjtu.notification.dto.NotificationPageResponse;
import com.sjtu.notification.dto.NotificationResponse;
import com.sjtu.notification.dto.UnreadCountResponse;
import com.sjtu.notification.repository.NotificationRepository;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class NotificationService {

    private static final TypeReference<Map<String, String>> PARAMS_TYPE = new TypeReference<>() { };

    private final NotificationRepository notifications;
    private final PermissionService permissions;
    private final NotificationStreamService streams;
    private final ObjectMapper json = new ObjectMapper();

    public NotificationService(
        NotificationRepository notifications,
        PermissionService permissions,
        NotificationStreamService streams
    ) {
        this.notifications = notifications;
        this.permissions = permissions;
        this.streams = streams;
    }

    @Transactional
    public void create(
        Long recipientUserId,
        NotificationType type,
        String templateKey,
        Map<String, ?> params,
        String resourceType,
        Object resourceId,
        String dedupeKey
    ) {
        if (recipientUserId == null) return;
        int inserted = notifications.insertIfMissing(
            recipientUserId,
            type.name(),
            templateKey,
            writeParams(params),
            resourceType,
            resourceId == null ? null : String.valueOf(resourceId),
            dedupeKey,
            Instant.now()
        );
        // 事务提交后再推送，前端收到信号重新拉取时能读到刚写入的通知。
        if (inserted > 0) notifyAfterCommit(recipientUserId);
    }

    private void notifyAfterCommit(Long recipientUserId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    streams.notifyUser(recipientUserId);
                }
            });
        } else {
            streams.notifyUser(recipientUserId);
        }
    }

    @Transactional(readOnly = true)
    public NotificationPageResponse list(
        AuthenticatedUser currentUser,
        Long beforeId,
        int limit,
        boolean unreadOnly
    ) {
        permissions.requirePermission(currentUser, PermissionKeys.NOTIFICATION_READ_OWN);
        if (limit < 1 || limit > 100 || (beforeId != null && beforeId < 1)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PAGE", "分页参数不合法");
        }
        List<Notification> rows = notifications.findPage(
            currentUser.id(), beforeId, unreadOnly, PageRequest.of(0, limit + 1)
        );
        boolean hasMore = rows.size() > limit;
        List<Notification> page = hasMore ? rows.subList(0, limit) : rows;
        String next = hasMore && !page.isEmpty() ? String.valueOf(page.get(page.size() - 1).getId()) : null;
        return new NotificationPageResponse(page.stream().map(this::response).toList(), next, hasMore);
    }

    @Transactional(readOnly = true)
    public UnreadCountResponse unreadCount(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.NOTIFICATION_READ_OWN);
        return new UnreadCountResponse(notifications.countByRecipientUserIdAndReadAtIsNull(currentUser.id()));
    }

    @Transactional
    public OkResponse markRead(AuthenticatedUser currentUser, Long notificationId) {
        permissions.requirePermission(currentUser, PermissionKeys.NOTIFICATION_UPDATE_OWN);
        Notification notification = notifications.findByIdAndRecipientUserId(notificationId, currentUser.id())
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND",
                "通知不存在"));
        if (notification.getReadAt() == null) notification.setReadAt(Instant.now());
        return OkResponse.success();
    }

    @Transactional
    public OkResponse markAllRead(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.NOTIFICATION_UPDATE_OWN);
        notifications.markAllRead(currentUser.id(), Instant.now());
        return OkResponse.success();
    }

    public long unreadCount(Long userId) {
        return userId == null ? 0 : notifications.countByRecipientUserIdAndReadAtIsNull(userId);
    }

    private NotificationResponse response(Notification notification) {
        return new NotificationResponse(
            String.valueOf(notification.getId()),
            notification.getType().apiValue(),
            notification.getTemplateKey(),
            readParams(notification.getPayloadJson()),
            notification.getResourceType(),
            notification.getResourceId(),
            notification.getReadAt() != null,
            notification.getCreatedAt()
        );
    }

    private String writeParams(Map<String, ?> params) {
        Map<String, String> values = new LinkedHashMap<>();
        if (params != null) {
            params.forEach((key, value) -> values.put(key, value == null ? "" : String.valueOf(value)));
        }
        try {
            return json.writeValueAsString(values);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialize notification params", e);
        }
    }

    private Map<String, String> readParams(String value) {
        try {
            return json.readValue(value, PARAMS_TYPE);
        } catch (JsonProcessingException e) {
            return Map.of();
        }
    }
}
