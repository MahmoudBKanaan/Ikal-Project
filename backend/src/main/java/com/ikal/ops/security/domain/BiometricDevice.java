package com.ikal.ops.security.domain;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.util.StringUtils;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Registered device credential used after local fingerprint unlock. */
@Entity
@Table(name = "biometric_devices")
public class BiometricDevice {

    private static final Set<String> PLATFORMS = Set.of("ANDROID", "IOS", "WEB", "UNKNOWN");

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "device_id", nullable = false, updatable = false)
    private UUID deviceId;

    @Column(name = "credential_hash", nullable = false, length = 512)
    private String credentialHash;

    @Column(nullable = false, length = 16)
    private String platform;

    @Column(name = "device_label", length = 80)
    private String deviceLabel;

    @Column(name = "last_used_at")
    private Instant lastUsedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "revoked_by")
    private UUID revokedBy;

    @Column(name = "revocation_reason", length = 255)
    private String revocationReason;

    protected BiometricDevice() {}

    public BiometricDevice(
            UUID userId,
            UUID deviceId,
            String credentialHash,
            String platform,
            String deviceLabel,
            Instant createdAt) {
        this.id = UUID.randomUUID();
        this.userId = Objects.requireNonNull(userId, "userId is required");
        this.deviceId = Objects.requireNonNull(deviceId, "deviceId is required");
        this.credentialHash = requireText(credentialHash, "credentialHash is required");
        this.platform = requirePlatform(platform);
        this.deviceLabel = normalizeLabel(deviceLabel);
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
    }

    public void replaceCredential(String credentialHash, String platform, String deviceLabel) {
        if (revokedAt != null) {
            throw new IllegalStateException("Biometric device is revoked");
        }
        this.credentialHash = requireText(credentialHash, "credentialHash is required");
        this.platform = requirePlatform(platform);
        this.deviceLabel = normalizeLabel(deviceLabel);
    }

    public void markUsed(Instant usedAt) {
        Instant timestamp = Objects.requireNonNull(usedAt, "usedAt is required");
        if (!isActiveAt(timestamp)) {
            throw new IllegalStateException("Biometric device is not usable");
        }
        this.lastUsedAt = timestamp;
    }

    public void revoke(Instant revokedAt, UUID revokedBy, String reason) {
        if (this.revokedAt != null) {
            return;
        }
        this.revokedAt = Objects.requireNonNull(revokedAt, "revokedAt is required");
        this.revokedBy = revokedBy;
        this.revocationReason = requireText(reason, "revocationReason is required");
    }

    public boolean isActiveAt(Instant now) {
        return revokedAt == null && !Objects.requireNonNull(now, "now is required").isBefore(createdAt);
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public String getCredentialHash() {
        return credentialHash;
    }

    public String getPlatform() {
        return platform;
    }

    public String getDeviceLabel() {
        return deviceLabel;
    }

    public Instant getLastUsedAt() {
        return lastUsedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    private static String requirePlatform(String platform) {
        String normalized = requireText(platform, "platform is required").toUpperCase(Locale.ROOT);
        if (!PLATFORMS.contains(normalized)) {
            throw new IllegalArgumentException("platform is not supported");
        }
        return normalized;
    }

    private static String normalizeLabel(String deviceLabel) {
        if (!StringUtils.hasText(deviceLabel)) {
            return null;
        }
        return deviceLabel.trim();
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
