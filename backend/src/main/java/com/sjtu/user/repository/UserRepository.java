package com.sjtu.user.repository;

import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.email = :email")
    Optional<User> findLoginAccountForUpdate(@Param("email") String email);

    Optional<User> findByStudentId(String studentId);

    List<User> findByRoleOrderByIdAsc(Role role);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        select u from User u
        where (:query is null
            or locate(lower(:query), lower(u.name)) > 0
            or locate(lower(:query), lower(u.email)) > 0
            or locate(lower(:query), lower(u.studentId)) > 0)
          and (:role is null or u.role = :role)
          and (:status is null or u.status = :status)
        """)
    Page<User> search(
        @Param("query") String query,
        @Param("role") Role role,
        @Param("status") com.sjtu.user.domain.UserStatus status,
        Pageable pageable
    );

    @Query("select count(u) from User u where u.createdAt >= :start and u.createdAt < :end")
    long countCreatedInRange(@Param("start") Instant start, @Param("end") Instant end);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByStudentId(String studentId);
}
