package com.ikal.ops.security.repository;

import com.ikal.ops.security.domain.OtpStatus;
import com.ikal.ops.security.domain.OtpVerification;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OtpVerificationRepository extends JpaRepository<OtpVerification, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select verification from OtpVerification verification where verification.id = :id")
    java.util.Optional<OtpVerification> findLockedById(@Param("id") UUID id);

    List<OtpVerification> findByPhoneAndPurposeAndStatus(String phone, String purpose, OtpStatus status);

    List<OtpVerification> findByStatusAndExpiresAtLessThanEqual(OtpStatus status, Instant expiresAt);
}
