package com.sjtu.outcome.repository;

import com.sjtu.outcome.domain.Outcome;
import com.sjtu.outcome.domain.OutcomeReviewStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutcomeRepository extends JpaRepository<Outcome, Long> {

    List<Outcome> findByProjectIdOrderBySubmittedAtDesc(Long projectId);

    List<Outcome> findByProjectIdInOrderBySubmittedAtDesc(Collection<Long> projectIds);

    Optional<Outcome> findByIdAndProjectIdIn(Long id, Collection<Long> projectIds);

    Optional<Outcome> findByIdAndProjectIdAndSubmitterId(Long id, Long projectId, Long submitterId);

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
