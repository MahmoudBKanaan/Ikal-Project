package com.ikal.ops.delivery.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "delivery_carrier_whatsapp_dispatches")
public class CarrierWhatsAppDispatch extends IkalScopedEntity {
    @Column(name = "delivery_id", nullable = false, updatable = false) private UUID deliveryId;
    @Column(name = "carrier_id", nullable = false, updatable = false) private UUID carrierId;
    @Column(name = "destination", nullable = false, updatable = false, length = 16) private String destination;
    @Column(name = "locale", nullable = false, updatable = false, length = 2) private String locale;
    @Column(name = "message", nullable = false, updatable = false, length = 4096) private String message;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20) private CarrierWhatsAppDispatchStatus status;
    @Column(name = "attempt_count", nullable = false) private int attemptCount;
    @Column(name = "next_attempt_at", nullable = false) private Instant nextAttemptAt;
    @Column(name = "sent_at") private Instant sentAt;
    @Column(name = "cancelled_at") private Instant cancelledAt;
    @Column(name = "provider_message_id", length = 255) private String providerMessageId;
    @Column(name = "last_error", length = 1000) private String lastError;

    protected CarrierWhatsAppDispatch() {}

    public CarrierWhatsAppDispatch(UUID companyId, UUID deliveryId, UUID carrierId,
            String destination, String locale, String message, Instant now) {
        super(companyId);
        this.deliveryId = Objects.requireNonNull(deliveryId, "deliveryId is required");
        this.carrierId = Objects.requireNonNull(carrierId, "carrierId is required");
        this.destination = Objects.requireNonNull(destination, "destination is required");
        this.locale = Objects.requireNonNull(locale, "locale is required");
        this.message = Objects.requireNonNull(message, "message is required");
        this.status = CarrierWhatsAppDispatchStatus.PENDING;
        this.nextAttemptAt = Objects.requireNonNull(now, "now is required");
    }

    public void markSent(String providerMessageId, Instant now, UUID actorId) {
        this.attemptCount++;
        this.status = CarrierWhatsAppDispatchStatus.SENT;
        this.sentAt = Objects.requireNonNull(now, "now is required");
        this.providerMessageId = Objects.requireNonNull(providerMessageId,
                "providerMessageId is required");
        this.lastError = null;
        markUpdated(actorId);
    }

    public void markFailed(String error, Instant now, UUID actorId) {
        this.attemptCount++;
        this.status = CarrierWhatsAppDispatchStatus.FAILED;
        this.lastError = sanitizeError(error);
        long delaySeconds = Math.min(300, 5L << Math.min(attemptCount - 1, 6));
        this.nextAttemptAt = now.plus(Duration.ofSeconds(delaySeconds));
        markUpdated(actorId);
    }

    public void cancel(Instant now, UUID actorId) {
        if (status == CarrierWhatsAppDispatchStatus.SENT) return;
        status = CarrierWhatsAppDispatchStatus.CANCELLED;
        cancelledAt = Objects.requireNonNull(now, "now is required");
        lastError = null;
        markUpdated(actorId);
    }

    public boolean mayAttempt() {
        return (status == CarrierWhatsAppDispatchStatus.PENDING
                || status == CarrierWhatsAppDispatchStatus.FAILED) && attemptCount < 5;
    }

    private static String sanitizeError(String error) {
        String value = error == null || error.isBlank() ? "WhatsApp delivery failed" : error.trim();
        return value.length() <= 1000 ? value : value.substring(0, 1000);
    }

    public UUID getDeliveryId() { return deliveryId; }
    public UUID getCarrierId() { return carrierId; }
    public String getDestination() { return destination; }
    public String getLocale() { return locale; }
    public String getMessage() { return message; }
    public CarrierWhatsAppDispatchStatus getStatus() { return status; }
    public int getAttemptCount() { return attemptCount; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
}
