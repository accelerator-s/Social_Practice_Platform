package com.sjtu.superadmin.repository;

import com.sjtu.superadmin.domain.AlertStatus;
import com.sjtu.superadmin.domain.OpsAlert;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OpsAlertRepository extends JpaRepository<OpsAlert, Long> {

    Optional<OpsAlert> findByDedupeKey(String dedupeKey);

    List<OpsAlert> findTop100ByOrderByLastFiredAtDesc();

    long countByStatus(AlertStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from OpsAlert a where a.id = :id")
    Optional<OpsAlert> findByIdForUpdate(@Param("id") Long id);
}
