package com.sjtu.project.repository;

import com.sjtu.project.domain.ProjectLocation;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectLocationRepository extends JpaRepository<ProjectLocation, Long> {

    List<ProjectLocation> findByProjectIdOrderBySeqAsc(Long projectId);

    Optional<ProjectLocation> findByProjectIdAndSeq(Long projectId, int seq);

    List<ProjectLocation> findByProjectIdInOrderByProjectIdAscSeqAsc(Collection<Long> projectIds);

    void deleteByProjectId(Long projectId);

    long countByProjectId(Long projectId);
}
