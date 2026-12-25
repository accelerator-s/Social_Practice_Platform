package com.sjtu.project.repository;

import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectListingStatus;
import com.sjtu.project.domain.ProjectReviewStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant start, Instant end);

    List<Project> findByReviewStatusOrderByReviewedAtDesc(ProjectReviewStatus reviewStatus);

    List<Project> findByReviewStatusAndListingStatusOrderByReviewedAtDesc(
        ProjectReviewStatus reviewStatus,
        ProjectListingStatus listingStatus
    );

    List<Project> findByReviewStatusAndListingStatusAndOnHomepageTrueOrderByReviewedAtDesc(
        ProjectReviewStatus reviewStatus,
        ProjectListingStatus listingStatus
    );

    Optional<Project> findByIdAndReviewStatus(Long id, ProjectReviewStatus reviewStatus);

    Optional<Project> findByIdAndReviewStatusAndListingStatus(
        Long id,
        ProjectReviewStatus reviewStatus,
        ProjectListingStatus listingStatus
    );

    List<Project> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);

    Optional<Project> findByIdAndOwnerId(Long id, Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Project p where p.id = :id")
    Optional<Project> findByIdForUpdate(@Param("id") Long id);

    List<Project> findByReviewStatusInOrderBySubmittedAtDesc(Collection<ProjectReviewStatus> statuses);

    long countByReviewStatus(ProjectReviewStatus reviewStatus);
}
