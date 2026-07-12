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

    List<Activity> findByProjectIdOrderByStartDateAsc(Long projectId);

    List<Activity> findByProjectIdInOrderByStartDateAsc(Collection<Long> projectIds);

    Optional<Activity> findByIdAndProjectId(Long id, Long projectId);

    // 报名时锁活动行，配合名额判断避免并发超卖。
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Activity a where a.id = :id")
    Optional<Activity> findByIdForUpdate(@Param("id") Long id);
}
