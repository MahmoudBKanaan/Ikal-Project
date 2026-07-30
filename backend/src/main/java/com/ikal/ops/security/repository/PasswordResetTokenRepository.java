package com.ikal.ops.security.repository;

import com.ikal.ops.security.domain.PasswordResetToken;
import com.ikal.ops.security.domain.PasswordResetTokenStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, UUID> {

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select token from PasswordResetToken token where token.tokenHash = :tokenHash")
    Optional<PasswordResetToken> findLockedByTokenHash(@Param("tokenHash") String tokenHash);

    List<PasswordResetToken> findByUserIdAndStatus(UUID userId, PasswordResetTokenStatus status);

    List<PasswordResetToken> findByStatusAndExpiresAtLessThanEqual(
            PasswordResetTokenStatus status, Instant expiresAt);
}
