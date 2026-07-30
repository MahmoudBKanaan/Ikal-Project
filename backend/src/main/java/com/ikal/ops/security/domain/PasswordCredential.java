package com.ikal.ops.security.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;

/** SKB v3 local-password credential. Plaintext passwords must never reach this entity. */
@Entity
@Table(name = "password_credentials")
public class PasswordCredential {

    private static final Pattern ENCODED_PASSWORD_HASH = Pattern.compile(
            "^(?:\\$argon2(?:id|i|d)\\$|\\$2[aby]\\$|\\{(?:argon2|bcrypt|scrypt|pbkdf2)\\}).+");

    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "password_hash", nullable = false, length = 512)
    private String passwordHash;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    @Column(name = "force_reset", nullable = false)
    private boolean forceReset;

    protected PasswordCredential() {
    }

    public PasswordCredential(UUID userId, String passwordHash, Instant changedAt, boolean forceReset) {
        this.userId = Objects.requireNonNull(userId, "userId is required");
        this.passwordHash = requireHash(passwordHash);
        this.changedAt = Objects.requireNonNull(changedAt, "changedAt is required");
        this.forceReset = forceReset;
    }

    public void changePasswordHash(String passwordHash, Instant changedAt, boolean forceReset) {
        this.passwordHash = requireHash(passwordHash);
        this.changedAt = Objects.requireNonNull(changedAt, "changedAt is required");
        this.forceReset = forceReset;
    }

    public void requireReset() {
        this.forceReset = true;
    }

    public void clearForceReset() {
        this.forceReset = false;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public boolean isForceReset() {
        return forceReset;
    }

    private static String requireHash(String passwordHash) {
        if (!StringUtils.hasText(passwordHash)) {
            throw new IllegalArgumentException("passwordHash is required");
        }
        String normalized = passwordHash.trim();
        if (!ENCODED_PASSWORD_HASH.matcher(normalized).matches()) {
            throw new IllegalArgumentException("passwordHash must use an approved encoded hash format");
        }
        return normalized;
    }
}
