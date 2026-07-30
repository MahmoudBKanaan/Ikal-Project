package com.ikal.ops.customer.domain;

import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Immutable evidence event for the customer consent lifecycle. */
@Entity
@Table(name = "customer_consent_history")
public class CustomerConsentHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "consent_id", nullable = false, updatable = false)
    private CustomerConsent consent;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, updatable = false, length = 50)
    private ConsentType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, updatable = false, length = 50)
    private ConsentHistoryAction action;

    @Column(name = "source", nullable = false, updatable = false, length = 100)
    private String source;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @Column(name = "actor_user_id", nullable = false, updatable = false)
    private UUID actorUserId;

    protected CustomerConsentHistory() {
    }

    public CustomerConsentHistory(
            UUID customerId,
            CustomerConsent consent,
            ConsentType type,
            ConsentHistoryAction action,
            String source,
            Instant occurredAt,
            UUID actorUserId) {
        this.customerId = Objects.requireNonNull(customerId, "customerId is required");
        this.consent = Objects.requireNonNull(consent, "consent is required");
        this.type = Objects.requireNonNull(type, "type is required");
        this.action = Objects.requireNonNull(action, "action is required");
        this.source = requireSource(source);
        this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt is required");
        this.actorUserId = Objects.requireNonNull(actorUserId, "actorUserId is required");
    }

    public UUID getId() { return id; }
    public UUID getCustomerId() { return customerId; }
    public UUID getConsentId() { return consent.getId(); }
    public ConsentType getType() { return type; }
    public ConsentHistoryAction getAction() { return action; }
    public String getSource() { return source; }
    public Instant getOccurredAt() { return occurredAt; }
    public UUID getActorUserId() { return actorUserId; }

    private static String requireSource(String value) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException("source is required");
        }
        String normalized = value.trim();
        if (normalized.length() > 100
                || normalized.chars().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException("source is invalid");
        }
        return normalized;
    }
}
