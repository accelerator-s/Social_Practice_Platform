package com.sjtu.auth.repository;

import com.sjtu.auth.domain.EmailVerificationCode;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmailVerificationCodeRepository extends JpaRepository<EmailVerificationCode, Long> {

    Optional<EmailVerificationCode> findFirstByEmailIgnoreCaseAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(
        String email,
        String purpose
    );

    @Modifying
    @Query("""
        update EmailVerificationCode code
        set code.consumedAt = :consumedAt
        where lower(code.email) = lower(:email)
          and code.purpose = :purpose
          and code.consumedAt is null
        """)
    int consumeActiveCodes(
        @Param("email") String email,
        @Param("purpose") String purpose,
        @Param("consumedAt") Instant consumedAt
    );

    @Modifying
    @Query("""
        update EmailVerificationCode code
        set code.consumedAt = :consumedAt
        where code.id = :id
          and code.consumedAt is null
          and code.expiresAt > :now
        """)
    int consumeCodeIfActive(
        @Param("id") Long id,
        @Param("now") Instant now,
        @Param("consumedAt") Instant consumedAt
    );

    long deleteByExpiresAtBefore(Instant cutoff);

    long deleteByConsumedAtBefore(Instant cutoff);
}
