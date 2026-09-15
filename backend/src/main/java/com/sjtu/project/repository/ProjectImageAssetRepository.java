package com.sjtu.project.repository;

import com.sjtu.project.domain.ProjectImageAsset;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectImageAssetRepository extends JpaRepository<ProjectImageAsset, Long> {

    List<ProjectImageAsset> findByProjectIdOrderByCreatedAtAscIdAsc(Long projectId);
}
