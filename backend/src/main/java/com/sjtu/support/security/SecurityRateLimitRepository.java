package com.sjtu.support.security;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SecurityRateLimitRepository extends JpaRepository<SecurityRateLimit, Long> {

    Optional<SecurityRateLimit> findByRateKey(String rateKey);

    List<SecurityRateLimit> findByRateKeyStartingWithAndLockedUntilAfter(String prefix, Instant now);

    long countByRateKeyStartingWithAndLockedUntilAfter(String prefix, Instant now);

    void deleteByRateKey(String rateKey);

    @Modifying
    @Query("delete from SecurityRateLimit r where r.rateKey = :rateKey and r.lockedUntil > :now")
    int deleteActiveLock(@Param("rateKey") String rateKey, @Param("now") Instant now);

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
}
