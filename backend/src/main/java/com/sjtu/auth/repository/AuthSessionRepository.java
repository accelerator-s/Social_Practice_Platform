package com.sjtu.auth.repository;

import com.sjtu.auth.domain.AuthSession;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuthSessionRepository extends JpaRepository<AuthSession, Long> {

    Optional<AuthSession> findByTokenHash(String tokenHash);

    @Modifying
    @Query("""
        update AuthSession session
        set session.revokedAt = :revokedAt
        where session.user.id = :userId
          and session.revokedAt is null
        """)
    int revokeActiveSessionsByUserId(
        @Param("userId") Long userId,
        @Param("revokedAt") Instant revokedAt
    );

    @Modifying
    @Query("""
        update AuthSession session
        set session.revokedAt = :revokedAt
        where session.user.id = :userId
          and session.tokenHash <> :tokenHash
          and session.revokedAt is null
        """)
    int revokeOtherActiveSessionsByUserId(
        @Param("userId") Long userId,
        @Param("tokenHash") String tokenHash,
        @Param("revokedAt") Instant revokedAt
    );

    long deleteByExpiresAtBefore(Instant cutoff);

    long deleteByRevokedAtBefore(Instant cutoff);
}