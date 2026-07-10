package com.sjtu.project.repository;

import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectListingStatus;
import com.sjtu.project.domain.ProjectReviewStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, Long> {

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

    List<Project> findByReviewStatusInOrderBySubmittedAtDesc(Collection<ProjectReviewStatus> statuses);

    long countByReviewStatus(ProjectReviewStatus reviewStatus);
}
