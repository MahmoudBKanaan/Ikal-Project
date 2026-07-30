package com.ikal.ops.security.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;

/** One-time password-reset token record. Only the SHA-256 token hash is persisted. */
@Entity
@Table(name = "password_reset_tokens")
public class PasswordResetToken {

    private static final Pattern SHA_256_HEX = Pattern.compile("[0-9a-f]{64}");

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "token_hash", nullable = false, unique = true, updatable = false, length = 64)
    private String tokenHash;

    @Column(name = "issued_at", nullable = false, updatable = false)
    private Instant issuedAt;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private PasswordResetTokenStatus status;

    @Column(name = "request_ip_address", length = 64)
    private String requestIpAddress;

    protected PasswordResetToken() {
    }

    public PasswordResetToken(
            UUID userId,
            String tokenHash,
            Instant issuedAt,
            Instant expiresAt,
            String requestIpAddress) {
        this.userId = Objects.requireNonNull(userId, "userId is required");
        this.tokenHash = requireSha256Hash(tokenHash);
        this.issuedAt = Objects.requireNonNull(issuedAt, "issuedAt is required");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt is required");
        if (!expiresAt.isAfter(issuedAt)) {
            throw new IllegalArgumentException("expiresAt must be after issuedAt");
        }
        this.status = PasswordResetTokenStatus.PENDING;
        this.requestIpAddress = optionalText(requestIpAddress);
    }

    public void use(Instant usedAt) {
        Instant timestamp = Objects.requireNonNull(usedAt, "usedAt is required");
        requirePending();
        if (timestamp.isBefore(issuedAt)) {
            throw new IllegalArgumentException("usedAt must not be before issuedAt");
        }
        if (!timestamp.isBefore(expiresAt)) {
            status = PasswordResetTokenStatus.EXPIRED;
            throw new IllegalStateException("Password reset token has expired");
        }
        this.usedAt = timestamp;
        this.status = PasswordResetTokenStatus.USED;
    }

    public void revoke(Instant revokedAt) {
        Instant timestamp = Objects.requireNonNull(revokedAt, "revokedAt is required");
        requirePending();
        if (timestamp.isBefore(issuedAt)) {
            throw new IllegalArgumentException("revokedAt must not be before issuedAt");
        }
        this.revokedAt = timestamp;
        this.status = PasswordResetTokenStatus.REVOKED;
    }

    public void expire(Instant now) {
        Instant timestamp = Objects.requireNonNull(now, "now is required");
        if (status == PasswordResetTokenStatus.PENDING && !timestamp.isBefore(expiresAt)) {
            status = PasswordResetTokenStatus.EXPIRED;
        }
    }

    public boolean isUsableAt(Instant now) {
        Instant timestamp = Objects.requireNonNull(now, "now is required");
        return status == PasswordResetTokenStatus.PENDING
                && !timestamp.isBefore(issuedAt)
                && timestamp.isBefore(expiresAt);
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getUsedAt() {
        return usedAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public PasswordResetTokenStatus getStatus() {
        return status;
    }

    public String getRequestIpAddress() {
        return requestIpAddress;
    }

    private void requirePending() {
        if (status != PasswordResetTokenStatus.PENDING) {
            throw new IllegalStateException("Password reset token is not pending");
        }
    }

    private static String requireSha256Hash(String tokenHash) {
        if (!StringUtils.hasText(tokenHash)) {
            throw new IllegalArgumentException("tokenHash is required");
        }
        String normalized = tokenHash.trim().toLowerCase(Locale.ROOT);
        if (!SHA_256_HEX.matcher(normalized).matches()) {
            throw new IllegalArgumentException("tokenHash must be a SHA-256 hexadecimal hash");
        }
        return normalized;
    }

    private static String optionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
