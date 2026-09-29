package com.sjtu.activity.repository;

import com.sjtu.activity.domain.Activity;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ActivityRepository extends JpaRepository<Activity, Long> {

    List<Activity> findByArchivedAtIsNull();

    List<Activity> findByProjectIdAndArchivedAtIsNullOrderByStartDateAsc(Long projectId);

    List<Activity> findByProjectIdInAndArchivedAtIsNullOrderByStartDateAsc(Collection<Long> projectIds);

    boolean existsByProjectIdAndArchivedAtIsNull(Long projectId);

    // 报名时锁活动行，配合名额判断避免并发超卖。
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Activity a where a.id = :id and a.archivedAt is null")
    Optional<Activity> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Activity a where a.id = :id and a.projectId = :projectId and a.archivedAt is null")
    Optional<Activity> findByIdAndProjectIdForUpdate(
        @Param("id") Long id,
        @Param("projectId") Long projectId
    );
}
