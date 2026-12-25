package com.sjtu.outcome.repository;

import com.sjtu.outcome.domain.Outcome;
import com.sjtu.outcome.domain.OutcomeReviewStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutcomeRepository extends JpaRepository<Outcome, Long> {

    long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant start, Instant end);
    @org.springframework.data.jpa.repository.Modifying
    @Query("update Outcome o set o.category = null where o.category.id = :categoryId")
    void clearCategory(@Param("categoryId") Long categoryId);


    List<Outcome> findByProjectIdInOrderBySubmittedAtDesc(Collection<Long> projectIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select o from Outcome o
        where o.id = :id and o.projectId = :projectId and o.submitterId = :submitterId
        """)
    Optional<Outcome> findByIdAndProjectIdAndSubmitterIdForUpdate(
        @Param("id") Long id,
        @Param("projectId") Long projectId,
        @Param("submitterId") Long submitterId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Outcome o where o.id = :id")
    Optional<Outcome> findByIdForUpdate(@Param("id") Long id);

    List<Outcome> findAllByOrderBySubmittedAtDesc();

    List<Outcome> findByReviewStatus(OutcomeReviewStatus reviewStatus);

    List<Outcome> findBySubmittedAtAfter(Instant cutoff);

    // 治理扫描用：统计窗口期内被驳回次数达到阈值的提交人。
    @Query("""
        select o.submitterId, count(o)
        from Outcome o
        where o.reviewStatus = :status and o.reviewedAt >= :cutoff
        group by o.submitterId
        having count(o) >= :minCount
        """)
    List<Object[]> countGroupedBySubmitterSince(
        @Param("status") OutcomeReviewStatus status,
        @Param("cutoff") Instant cutoff,
        @Param("minCount") long minCount
    );

    long countBySubmitterId(Long submitterId);

    long countByReviewStatus(OutcomeReviewStatus reviewStatus);

    long countByProjectIdInAndReviewStatus(Collection<Long> projectIds, OutcomeReviewStatus reviewStatus);

    Optional<Outcome> findByIdAndReviewStatus(Long id, OutcomeReviewStatus reviewStatus);

    List<Outcome> findByReviewStatusInOrderByReviewedAtDesc(Collection<OutcomeReviewStatus> statuses);

    List<Outcome> findByReviewStatusAndProjectIdInOrderByReviewedAtDesc(
        OutcomeReviewStatus reviewStatus,
        Collection<Long> projectIds
    );
}
