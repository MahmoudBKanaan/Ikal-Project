package com.ikal.ops.notification.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "notification_delivery_attempts")
public class NotificationDeliveryAttempt {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "ikal_company_id", nullable = false, updatable = false)
    private UUID companyId;
    @Column(name = "dispatch_id", nullable = false, updatable = false)
    private UUID dispatchId;
    @Column(name = "attempt_number", nullable = false, updatable = false)
    private int attemptNumber;
    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, updatable = false, length = 30)
    private NotificationChannel channel;
    @Column(name = "provider", nullable = false, updatable = false, length = 80)
    private String provider;
    @Column(name = "destination_masked", updatable = false, length = 512)
    private String destinationMasked;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, updatable = false, length = 20)
    private NotificationDeliveryStatus status;
    @Column(name = "external_id", updatable = false, length = 255)
    private String externalId;
    @Column(name = "last_error", updatable = false, length = 1000)
    private String lastError;
    @Column(name = "attempted_at", nullable = false, updatable = false)
    private Instant attemptedAt;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "created_by", updatable = false)
    private UUID createdBy;

    protected NotificationDeliveryAttempt() {}

    public static NotificationDeliveryAttempt sent(UUID companyId, UUID dispatchId, int number,
            NotificationChannel channel, String destination, String externalId, UUID actor, Instant at) {
        return new NotificationDeliveryAttempt(companyId, dispatchId, number, channel, destination,
                NotificationDeliveryStatus.SENT, Objects.requireNonNull(externalId), null, actor, at);
    }

    public static NotificationDeliveryAttempt failed(UUID companyId, UUID dispatchId, int number,
            NotificationChannel channel, String destination, String error, UUID actor, Instant at) {
        return new NotificationDeliveryAttempt(companyId, dispatchId, number, channel, destination,
                NotificationDeliveryStatus.FAILED, null, safeError(error), actor, at);
    }

    private NotificationDeliveryAttempt(UUID companyId, UUID dispatchId, int attemptNumber,
            NotificationChannel channel, String destinationMasked, NotificationDeliveryStatus status,
            String externalId, String lastError, UUID actor, Instant at) {
        this.companyId = Objects.requireNonNull(companyId);
        this.dispatchId = Objects.requireNonNull(dispatchId);
        if (attemptNumber < 1) throw new IllegalArgumentException("attempt number must be positive");
        this.attemptNumber = attemptNumber;
        this.channel = Objects.requireNonNull(channel);
        this.provider = "LOCAL_GATEWAY";
        this.destinationMasked = destinationMasked;
        this.status = Objects.requireNonNull(status);
        this.externalId = externalId;
        this.lastError = lastError;
        this.createdBy = actor;
        this.attemptedAt = Objects.requireNonNull(at);
        this.createdAt = at;
    }

    private static String safeError(String value) {
        String normalized = value == null || value.isBlank() ? "notification delivery failed" : value.trim();
        return normalized.substring(0, Math.min(1000, normalized.length()));
    }

    public UUID getId() { return id; }
    public UUID getDispatchId() { return dispatchId; }
    public int getAttemptNumber() { return attemptNumber; }
    public NotificationChannel getChannel() { return channel; }
    public String getProvider() { return provider; }
    public String getDestinationMasked() { return destinationMasked; }
    public NotificationDeliveryStatus getStatus() { return status; }
    public String getExternalId() { return externalId; }
    public String getLastError() { return lastError; }
    public Instant getAttemptedAt() { return attemptedAt; }
}
