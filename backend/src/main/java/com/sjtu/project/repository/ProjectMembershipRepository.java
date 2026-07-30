package com.sjtu.project.repository;

import com.sjtu.project.domain.ProjectMembership;
import com.sjtu.project.domain.ProjectMembershipRequestType;
import com.sjtu.project.domain.ProjectMembershipStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectMembershipRepository extends JpaRepository<ProjectMembership, Long> {

    Optional<ProjectMembership> findByProjectIdAndUserId(Long projectId, Long userId);

    List<ProjectMembership> findByProjectIdAndStatusInOrderByCreatedAtAsc(
        Long projectId,
        Collection<ProjectMembershipStatus> statuses
    );

    List<ProjectMembership> findByProjectIdInAndStatusInOrderByCreatedAtAsc(
        Collection<Long> projectIds,
        Collection<ProjectMembershipStatus> statuses
    );

    List<ProjectMembership> findByProjectIdAndRequestTypeAndStatusOrderByCreatedAtAsc(
        Long projectId,
        ProjectMembershipRequestType requestType,
        ProjectMembershipStatus status
    );

    List<ProjectMembership> findByProjectIdInAndRequestTypeAndStatusOrderByCreatedAtAsc(
        Collection<Long> projectIds,
        ProjectMembershipRequestType requestType,
        ProjectMembershipStatus status
    );

    long countByProjectIdInAndRequestTypeAndStatus(
        Collection<Long> projectIds,
        ProjectMembershipRequestType requestType,
        ProjectMembershipStatus status
    );

    List<ProjectMembership> findByUserIdAndRequestTypeAndStatusOrderByCreatedAtDesc(
        Long userId,
        ProjectMembershipRequestType requestType,
        ProjectMembershipStatus status
    );

    @Query("select m.projectId from ProjectMembership m where m.userId = :userId and m.status in :statuses")
    List<Long> findProjectIdsByUserIdAndStatusIn(
        @Param("userId") Long userId,
        @Param("statuses") Collection<ProjectMembershipStatus> statuses
    );

    long countByProjectIdAndStatusIn(Long projectId, Collection<ProjectMembershipStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from ProjectMembership m where m.id = :id")
    Optional<ProjectMembership> findByIdForUpdate(@Param("id") Long id);

    @Modifying
    @Query("""
        update ProjectMembership membership
        set membership.status = com.sjtu.project.domain.ProjectMembershipStatus.CLOSED,
            membership.decidedBy = :decidedBy,
            membership.endedAt = :endedAt,
            membership.updatedAt = :endedAt
        where membership.projectId = :projectId
          and membership.status = com.sjtu.project.domain.ProjectMembershipStatus.PENDING
        """)
    int closePendingForFullProject(
        @Param("projectId") Long projectId,
        @Param("decidedBy") Long decidedBy,
        @Param("endedAt") Instant endedAt
    );
}
