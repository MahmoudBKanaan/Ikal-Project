package com.ikal.ops.security.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One-time login challenge bound to a registered biometric device. */
@Entity
@Table(name = "biometric_challenges")
public class BiometricChallenge {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "device_id", nullable = false, updatable = false)
    private UUID deviceId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(name = "consumed_at")
    private Instant consumedAt;

    protected BiometricChallenge() {}

    public BiometricChallenge(UUID deviceId, Instant createdAt, Instant expiresAt) {
        this.id = UUID.randomUUID();
        this.deviceId = Objects.requireNonNull(deviceId, "deviceId is required");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt is required");
        if (!expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException("expiresAt must be after createdAt");
        }
    }

    public void consume(Instant consumedAt) {
        Instant timestamp = Objects.requireNonNull(consumedAt, "consumedAt is required");
        if (this.consumedAt != null) {
            throw new IllegalStateException("Biometric challenge is already consumed");
        }
        if (timestamp.isBefore(createdAt) || !timestamp.isBefore(expiresAt)) {
            throw new IllegalStateException("Biometric challenge is not usable");
        }
        this.consumedAt = timestamp;
    }

    public boolean isUsableAt(Instant now) {
        Instant timestamp = Objects.requireNonNull(now, "now is required");
        return consumedAt == null && !timestamp.isBefore(createdAt) && timestamp.isBefore(expiresAt);
    }

    public UUID getId() {
        return id;
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
