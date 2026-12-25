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

    // 只写活跃时间，避免并发请求把已经被禁用或退出的会话写回未撤销状态。
    @Modifying
    @Query("""
        update AuthSession s set s.lastSeenAt = :now
        where s.id = :id and s.revokedAt is null and s.expiresAt > :now
        """)
    int touchIfActive(@Param("id") Long id, @Param("now") Instant now);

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

    // 在线人数口径：近一段时间有活动、未撤销且未过期的会话去重计数。
    @Query("""
        select count(distinct session.user.id) from AuthSession session
        where session.lastSeenAt > :activeCutoff
          and session.revokedAt is null
          and session.expiresAt > :now
        """)
    long countOnlineUsers(
        @Param("activeCutoff") Instant activeCutoff,
        @Param("now") Instant now
    );

    long deleteByExpiresAtBefore(Instant cutoff);

    long deleteByRevokedAtBefore(Instant cutoff);
}
