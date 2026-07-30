package com.ikal.ops.integration.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

/** Idempotency ledger entry for an externally supplied integration event. */
@Entity
@Table(name = "inbox_events")
public class InboxEvent extends BaseEntity {
    @Column(name = "provider", nullable = false, updatable = false, length = 80)
    private String provider;

    @Column(name = "external_event_id", nullable = false, updatable = false, length = 255)
    private String externalEventId;

    @Column(name = "payload_hash", nullable = false, updatable = false, length = 64)
    private String payloadHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private InboxStatus status;

    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt;

    protected InboxEvent() { }

    public InboxEvent(String provider, String externalEventId, String payloadHash) {
        this(provider, externalEventId, payloadHash, Instant.now());
    }

    InboxEvent(String provider, String externalEventId, String payloadHash, Instant receivedAt) {
        this.provider = requireProvider(provider);
        this.externalEventId = requireExternalEventId(externalEventId);
        this.payloadHash = requirePayloadHash(payloadHash);
        this.status = InboxStatus.RECEIVED;
        this.receivedAt = Objects.requireNonNull(receivedAt, "receivedAt is required");
    }

    public void markProcessing() {
        if (status != InboxStatus.RECEIVED && status != InboxStatus.FAILED) {
            throw new IllegalStateException("inbox event cannot process from " + status);
        }
        status = InboxStatus.PROCESSING;
    }

    public void markProcessed() {
        requireProcessing();
        status = InboxStatus.PROCESSED;
    }

    public void markFailed() {
        requireProcessing();
        status = InboxStatus.FAILED;
    }

    public boolean isTerminal() { return status == InboxStatus.PROCESSED; }

    /** Confirms that a redelivery carries exactly the originally received content. */
    public boolean hasPayloadHash(String candidateHash) {
        return payloadHash.equals(requirePayloadHash(candidateHash));
    }

    public String getProvider() { return provider; }
    public String getExternalEventId() { return externalEventId; }
    public String getPayloadHash() { return payloadHash; }
    public InboxStatus getStatus() { return status; }
    public Instant getReceivedAt() { return receivedAt; }

    private void requireProcessing() {
        if (status != InboxStatus.PROCESSING) {
            throw new IllegalStateException("inbox event is not processing");
        }
    }

    private static String requireProvider(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("provider is required");
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z][A-Z0-9_]{0,79}")) {
            throw new IllegalArgumentException("provider is invalid");
        }
        return normalized;
    }

    private static String requireExternalEventId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("externalEventId is required");
        }
        String normalized = value.trim();
        if (normalized.length() > 255
                || normalized.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("externalEventId is invalid");
        }
        return normalized;
    }

    private static String requirePayloadHash(String value) {
        if (value == null || !value.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("payloadHash must be a lowercase SHA-256 hash");
        }
        return value;
    }
}
