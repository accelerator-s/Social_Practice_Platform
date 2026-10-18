package com.sjtu.outcome.repository;
import com.sjtu.outcome.domain.OutcomeCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface OutcomeCategoryRepository extends JpaRepository<OutcomeCategory, Long> {
    List<OutcomeCategory> findByProjectIdOrderByIdAsc(Long projectId);
    Optional<OutcomeCategory> findByIdAndProjectId(Long id, Long projectId);
    boolean existsByProjectIdAndNameAndIdNot(Long projectId, String name, Long id);
}
