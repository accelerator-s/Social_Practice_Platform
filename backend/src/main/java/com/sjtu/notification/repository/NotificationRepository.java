package com.sjtu.notification.repository;

import com.sjtu.notification.domain.Notification;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    @Modifying
    @Query(value = """
        insert into notifications (
            recipient_user_id, type, template_key, payload_json,
            resource_type, resource_id, dedupe_key, created_at
        ) values (
            :recipientUserId, :type, :templateKey, :payloadJson,
            :resourceType, :resourceId, :dedupeKey, :createdAt
        ) on duplicate key update dedupe_key = dedupe_key
        """, nativeQuery = true)
    int insertIfMissing(
        @Param("recipientUserId") Long recipientUserId,
        @Param("type") String type,
        @Param("templateKey") String templateKey,
        @Param("payloadJson") String payloadJson,
        @Param("resourceType") String resourceType,
        @Param("resourceId") String resourceId,
        @Param("dedupeKey") String dedupeKey,
        @Param("createdAt") Instant createdAt
    );

    long countByRecipientUserIdAndReadAtIsNull(Long recipientUserId);

    Optional<Notification> findByIdAndRecipientUserId(Long id, Long recipientUserId);

    @Query("""
        select n from Notification n
        where n.recipientUserId = :recipientUserId
          and (:beforeId is null or n.id < :beforeId)
          and (:unreadOnly = false or n.readAt is null)
        order by n.id desc
        """)
    List<Notification> findPage(
        @Param("recipientUserId") Long recipientUserId,
        @Param("beforeId") Long beforeId,
        @Param("unreadOnly") boolean unreadOnly,
        Pageable pageable
    );

    @Modifying
    @Query("update Notification n set n.readAt = :readAt where n.recipientUserId = :recipientUserId and n.readAt is null")
    int markAllRead(@Param("recipientUserId") Long recipientUserId, @Param("readAt") Instant readAt);

    @Modifying
    @Query("""
        delete from Notification n
        where (n.readAt is not null and n.readAt < :readCutoff)
           or (n.readAt is null and n.createdAt < :unreadCutoff)
        """)
    int deleteExpired(@Param("readCutoff") Instant readCutoff, @Param("unreadCutoff") Instant unreadCutoff);
}
