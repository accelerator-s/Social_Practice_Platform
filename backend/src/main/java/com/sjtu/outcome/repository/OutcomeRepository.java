package com.sjtu.outcome.repository;

import com.sjtu.outcome.domain.Outcome;
import com.sjtu.outcome.domain.OutcomeReviewStatus;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutcomeRepository extends JpaRepository<Outcome, Long> {

    List<Outcome> findByProjectIdOrderBySubmittedAtDesc(Long projectId);

    List<Outcome> findByProjectIdInOrderBySubmittedAtDesc(Collection<Long> projectIds);

    Optional<Outcome> findByIdAndProjectIdIn(Long id, Collection<Long> projectIds);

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

    long countByReviewStatus(OutcomeReviewStatus reviewStatus);

    long countByProjectIdInAndReviewStatus(Collection<Long> projectIds, OutcomeReviewStatus reviewStatus);

    Optional<Outcome> findByIdAndReviewStatus(Long id, OutcomeReviewStatus reviewStatus);

    List<Outcome> findByReviewStatusInOrderByReviewedAtDesc(Collection<OutcomeReviewStatus> statuses);

    List<Outcome> findByReviewStatusAndProjectIdInOrderByReviewedAtDesc(
        OutcomeReviewStatus reviewStatus,
        Collection<Long> projectIds
    );
}
