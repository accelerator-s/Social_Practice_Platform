package com.sjtu.superadmin.repository;

import com.sjtu.superadmin.domain.VisitStat;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VisitStatRepository extends JpaRepository<VisitStat, Long> {

    Optional<VisitStat> findByStatDate(LocalDate statDate);

    List<VisitStat> findByStatDateGreaterThanEqual(LocalDate from);
}
