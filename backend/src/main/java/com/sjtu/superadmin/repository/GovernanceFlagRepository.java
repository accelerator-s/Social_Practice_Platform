package com.sjtu.superadmin.repository;

import com.sjtu.superadmin.domain.FlagStatus;
import com.sjtu.superadmin.domain.FlagSubjectType;
import com.sjtu.superadmin.domain.GovernanceFlag;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GovernanceFlagRepository extends JpaRepository<GovernanceFlag, Long> {

    Optional<GovernanceFlag> findBySubjectTypeAndSubjectIdAndRuleKey(
        FlagSubjectType subjectType,
        Long subjectId,
        String ruleKey
    );

    List<GovernanceFlag> findBySubjectTypeOrderByDetectedAtDesc(FlagSubjectType subjectType);

    List<GovernanceFlag> findBySubjectTypeAndStatus(FlagSubjectType subjectType, FlagStatus status);

    long countByStatus(FlagStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from GovernanceFlag f where f.id = :id")
    Optional<GovernanceFlag> findByIdForUpdate(@Param("id") Long id);
}
