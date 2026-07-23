package com.sjtu.support.security;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SecurityRateLimitRepository extends JpaRepository<SecurityRateLimit, Long> {

    Optional<SecurityRateLimit> findByRateKey(String rateKey);

    void deleteByRateKey(String rateKey);

    long deleteByUpdatedAtBeforeAndLockedUntilIsNull(Instant updatedAtCutoff);

    long deleteByUpdatedAtBeforeAndLockedUntilBefore(Instant updatedAtCutoff, Instant lockedUntilCutoff);

    @Modifying
    @Query(value = """
        insert into security_rate_limits (rate_key, request_count, window_started_at, updated_at)
        values (:rateKey, 0, :windowStartedAt, :updatedAt)
        on duplicate key update rate_key = rate_key
        """, nativeQuery = true)
    int insertIfMissing(
        @Param("rateKey") String rateKey,
        @Param("windowStartedAt") Instant windowStartedAt,
        @Param("updatedAt") Instant updatedAt
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from SecurityRateLimit r where r.rateKey = :rateKey")
    Optional<SecurityRateLimit> findByRateKeyForUpdate(@Param("rateKey") String rateKey);

    // 统计某 IP 在窗口内失败波及的不同账号数（喷洒检测）。标记行键形如 login:spray:<ip>:<account>。
    @Query("select count(r) from SecurityRateLimit r where r.rateKey like :prefix and r.updatedAt > :windowStart")
    long countActiveByRateKeyPrefix(@Param("prefix") String prefix, @Param("windowStart") Instant windowStart);
}
