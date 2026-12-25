package com.sjtu.superadmin.repository;

import com.sjtu.superadmin.domain.AuditLog;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("""
        select l from AuditLog l
        where (:action is null or l.action = :action)
          and (:userId is null or (l.targetType = 'user' and l.targetId = :userId))
          and (:query is null
            or locate(lower(:query), lower(l.actorName)) > 0
            or locate(lower(:query), lower(l.targetLabel)) > 0
            or locate(lower(:query), lower(l.targetId)) > 0
            or locate(lower(:query), lower(l.ip)) > 0
            or locate(lower(:query), lower(l.detail)) > 0)
        order by l.id desc
        """)
    Page<AuditLog> search(
        @Param("action") String action,
        @Param("userId") String userId,
        @Param("query") String query,
        Pageable pageable
    );

    long countByActionAndCreatedAtAfter(String action, Instant after);
}
