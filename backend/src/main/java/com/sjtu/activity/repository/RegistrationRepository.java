package com.sjtu.activity.repository;

import com.sjtu.activity.domain.Registration;
import com.sjtu.activity.domain.RegistrationStatus;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    List<Registration> findByActivityIdInOrderByCreatedAtAsc(Collection<Long> activityIds);

    Optional<Registration> findByActivityIdAndUserId(Long activityId, Long userId);

    long countByUserIdAndStatusIn(Long userId, Collection<RegistrationStatus> statuses);

    boolean existsByActivityId(Long activityId);

    boolean existsByActivityIdAndStatusIn(Long activityId, Collection<RegistrationStatus> statuses);

    long countByActivityIdAndStatusIn(Long activityId, Collection<RegistrationStatus> statuses);

    long countByActivityIdInAndStatus(Collection<Long> activityIds, RegistrationStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Registration r where r.activityId = :activityId and r.userId = :userId")
    Optional<Registration> findByActivityIdAndUserIdForUpdate(
        @Param("activityId") Long activityId,
        @Param("userId") Long userId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Registration r where r.id = :id and r.activityId in :activityIds")
    Optional<Registration> findByIdAndActivityIdInForUpdate(
        @Param("id") Long id,
        @Param("activityIds") Collection<Long> activityIds
    );

    List<Registration> findByUserIdAndActivityIdInAndStatusIn(
        Long userId,
        Collection<Long> activityIds,
        Collection<RegistrationStatus> statuses
    );

    // 目录页按活动汇总已占名额（待审+通过都占位），一次查询避免逐活动 count。
    @Query("""
        select r.activityId, count(r)
        from Registration r
        where r.activityId in :activityIds and r.status in :statuses
        group by r.activityId
        """)
    List<Object[]> countGroupedByActivity(
        @Param("activityIds") Collection<Long> activityIds,
        @Param("statuses") Collection<RegistrationStatus> statuses
    );
}
