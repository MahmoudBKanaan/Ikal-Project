package com.ikal.ops.security.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;

/** Server-side refresh-token record. Only a SHA-256 token hash is persisted. */
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

    private static final Pattern SHA_256_HEX = Pattern.compile("[0-9a-f]{64}");

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "token_hash", nullable = false, unique = true, updatable = false, length = 64)
    private String tokenHash;

    @Column(name = "token_family_id", nullable = false, updatable = false)
    private UUID tokenFamilyId;

    @Column(name = "issued_at", nullable = false, updatable = false)
    private Instant issuedAt;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(name = "last_used_at")
    private Instant lastUsedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "replaced_by_token_id")
    private UUID replacedByTokenId;

    @Column(name = "revocation_reason", length = 255)
    private String revocationReason;

    protected RefreshToken() {
    }

    public RefreshToken(
            UUID userId,
            String tokenHash,
            UUID tokenFamilyId,
            Instant issuedAt,
            Instant expiresAt) {
        this.userId = Objects.requireNonNull(userId, "userId is required");
        this.tokenHash = requireSha256Hash(tokenHash);
        this.tokenFamilyId = Objects.requireNonNull(tokenFamilyId, "tokenFamilyId is required");
        this.issuedAt = Objects.requireNonNull(issuedAt, "issuedAt is required");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt is required");
        if (!expiresAt.isAfter(issuedAt)) {
            throw new IllegalArgumentException("expiresAt must be after issuedAt");
        }
    }

    public void markUsed(Instant usedAt) {
        Instant timestamp = Objects.requireNonNull(usedAt, "usedAt is required");
        requireUsableAt(timestamp);
        this.lastUsedAt = timestamp;
    }

    public void rotate(UUID replacementTokenId, Instant revokedAt) {
        this.replacedByTokenId = Objects.requireNonNull(replacementTokenId, "replacementTokenId is required");
        revoke(revokedAt, "ROTATED");
    }

    public void revoke(Instant revokedAt, String reason) {
        if (this.revokedAt != null) {
            throw new IllegalStateException("Refresh token is already revoked");
        }
        Instant timestamp = Objects.requireNonNull(revokedAt, "revokedAt is required");
        if (timestamp.isBefore(issuedAt)) {
            throw new IllegalArgumentException("revokedAt must not be before issuedAt");
        }
        this.revokedAt = timestamp;
        this.revocationReason = requireText(reason, "revocationReason is required");
    }

    public boolean isUsableAt(Instant now) {
        Instant timestamp = Objects.requireNonNull(now, "now is required");
        return revokedAt == null && !timestamp.isBefore(issuedAt) && timestamp.isBefore(expiresAt);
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

    public UUID getTokenFamilyId() {
        return tokenFamilyId;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getLastUsedAt() {
        return lastUsedAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public UUID getReplacedByTokenId() {
        return replacedByTokenId;
    }

    public String getRevocationReason() {
        return revocationReason;
    }

    private void requireUsableAt(Instant timestamp) {
        if (!isUsableAt(timestamp)) {
            throw new IllegalStateException("Refresh token is not usable");
        }
    }

    private static String requireSha256Hash(String tokenHash) {
        String normalized = requireText(tokenHash, "tokenHash is required").toLowerCase(java.util.Locale.ROOT);
        if (!SHA_256_HEX.matcher(normalized).matches()) {
            throw new IllegalArgumentException("tokenHash must be a SHA-256 hexadecimal hash");
        }
        return normalized;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
