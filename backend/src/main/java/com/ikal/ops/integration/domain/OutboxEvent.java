package com.ikal.ops.integration.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Durable event awaiting publication to an external integration boundary. */
@Entity
@Table(name = "outbox_events")
public class OutboxEvent extends BaseEntity {
    @Column(name = "aggregate_type", nullable = false, updatable = false, length = 120)
    private String aggregateType;

    @Column(name = "aggregate_id", nullable = false, updatable = false)
    private UUID aggregateId;

    @Column(name = "event_type", nullable = false, updatable = false, length = 160)
    private String eventType;

    @Column(name = "payload_json", nullable = false, updatable = false, columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private String payloadJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private OutboxStatus status;

    @Column(name = "attempt_count", nullable = false)
    private Integer attemptCount;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    @Column(name = "last_error", length = 1000)
    private String lastError;

    @Column(name = "dead_lettered_at")
    private Instant deadLetteredAt;

    @Column(name = "dead_letter_reason", length = 500)
    private String deadLetterReason;

    protected OutboxEvent() { }

    public OutboxEvent(String aggregateType, UUID aggregateId, String eventType,
            String payloadJson) {
        this(aggregateType, aggregateId, eventType, payloadJson, Instant.now());
    }

    OutboxEvent(String aggregateType, UUID aggregateId, String eventType, String payloadJson,
            Instant firstAttemptAt) {
        this.aggregateType = requireIdentifier(aggregateType, "aggregateType", 120);
        this.aggregateId = Objects.requireNonNull(aggregateId, "aggregateId is required");
        this.eventType = requireIdentifier(eventType, "eventType", 160);
        this.payloadJson = requirePayload(payloadJson);
        this.status = OutboxStatus.PENDING;
        this.attemptCount = 0;
        this.nextAttemptAt = Objects.requireNonNull(firstAttemptAt, "firstAttemptAt is required");
    }

    public void claim(Instant now) {
        Instant timestamp = Objects.requireNonNull(now, "now is required");
        if (status != OutboxStatus.PENDING && status != OutboxStatus.FAILED) {
            throw new IllegalStateException("outbox event is not available for processing");
        }
        if (nextAttemptAt == null || nextAttemptAt.isAfter(timestamp)) {
            throw new IllegalStateException("outbox event is not due");
        }
        attemptCount = Math.addExact(attemptCount, 1);
        status = OutboxStatus.PROCESSING;
        nextAttemptAt = null;
    }

    public void markPublished() {
        requireProcessing();
        status = OutboxStatus.PUBLISHED;
        nextAttemptAt = null;
        lastError = null;
    }

    public void scheduleRetry(Instant nextAttemptAt) {
        scheduleRetry(Instant.now(), nextAttemptAt);
    }

    void scheduleRetry(Instant failedAt, Instant nextAttemptAt) {
        requireProcessing();
        Instant failureTime = Objects.requireNonNull(failedAt, "failedAt is required");
        Instant retryAt = Objects.requireNonNull(nextAttemptAt, "nextAttemptAt is required");
        if (!retryAt.isAfter(failureTime)) {
            throw new IllegalArgumentException("nextAttemptAt must be in the future");
        }
        this.status = OutboxStatus.FAILED;
        this.nextAttemptAt = retryAt;
        this.lastError = "Provider publication failed";
    }

    public void markDeadLetter() {
        deadLetter("Delivery attempts exhausted", Instant.now());
    }

    public void retryNow(Instant now) {
        Instant timestamp = Objects.requireNonNull(now, "now is required");
        if (status != OutboxStatus.FAILED && status != OutboxStatus.DEAD_LETTER) {
            throw new IllegalStateException("only failed or dead-letter events can be retried");
        }
        status = OutboxStatus.PENDING;
        nextAttemptAt = timestamp;
        lastError = null;
        deadLetteredAt = null;
        deadLetterReason = null;
    }

    public void deadLetter(String reason, Instant now) {
        if (status == OutboxStatus.PUBLISHED || status == OutboxStatus.DEAD_LETTER) {
            throw new IllegalStateException("outbox event cannot be dead-lettered from " + status);
        }
        String safeReason = requireReason(reason);
        status = OutboxStatus.DEAD_LETTER;
        nextAttemptAt = null;
        deadLetteredAt = Objects.requireNonNull(now, "now is required");
        deadLetterReason = safeReason;
    }

    public boolean isTerminal() {
        return status == OutboxStatus.PUBLISHED || status == OutboxStatus.DEAD_LETTER;
    }

    public String getAggregateType() { return aggregateType; }
    public UUID getAggregateId() { return aggregateId; }
    public String getEventType() { return eventType; }
    public String getPayloadJson() { return payloadJson; }
    public OutboxStatus getStatus() { return status; }
    public Integer getAttemptCount() { return attemptCount; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
    public String getLastError() { return lastError; }
    public Instant getDeadLetteredAt() { return deadLetteredAt; }
    public String getDeadLetterReason() { return deadLetterReason; }

    private void requireProcessing() {
        if (status != OutboxStatus.PROCESSING) {
            throw new IllegalStateException("outbox event is not processing");
        }
    }

    private static String requireIdentifier(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
        String normalized = value.trim();
        if (normalized.length() > maxLength || !normalized.matches("[A-Za-z][A-Za-z0-9_.:-]*")) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }

    private static String requirePayload(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("payloadJson is required");
        }
        return value;
    }

    private static String requireReason(String value) {
        if (value == null || value.isBlank() || value.trim().length() > 500
                || value.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("dead-letter reason is invalid");
        }
        return value.trim();
    }
}
