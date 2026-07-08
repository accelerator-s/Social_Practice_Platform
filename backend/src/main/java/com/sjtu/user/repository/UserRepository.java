package com.sjtu.user.repository;

import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByStudentId(String studentId);

    List<User> findByRoleOrderByIdAsc(Role role);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByStudentId(String studentId);
}