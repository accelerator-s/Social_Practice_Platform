package com.sjtu.superadmin.repository;

import com.sjtu.superadmin.domain.AlertStatus;
import com.sjtu.superadmin.domain.OpsAlert;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OpsAlertRepository extends JpaRepository<OpsAlert, Long> {

    Optional<OpsAlert> findByDedupeKey(String dedupeKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from OpsAlert a where a.dedupeKey = :key")
    Optional<OpsAlert> findByDedupeKeyForUpdate(@Param("key") String key);

    @Query("""
        select a from OpsAlert a where :status is null or a.status = :status
        order by a.lastFiredAt desc, a.id desc
        """)
    Page<OpsAlert> search(@Param("status") AlertStatus status, Pageable pageable);

    long countByStatus(AlertStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from OpsAlert a where a.id = :id")
    Optional<OpsAlert> findByIdForUpdate(@Param("id") Long id);
}
