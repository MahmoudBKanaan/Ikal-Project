package com.ikal.ops.customer.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Current customer consent state with grant/withdrawal evidence (SKB v3 section 22.3). */
@Entity
@Table(
        name = "customer_consents",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_customer_consents_customer_type",
                columnNames = {"customer_id", "type"}))
public class CustomerConsent extends BaseEntity {

    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, updatable = false, length = 50)
    private ConsentType type;

    @Column(name = "granted", nullable = false)
    private boolean granted;

    @Column(name = "granted_at")
    private Instant grantedAt;

    @Column(name = "withdrawn_at")
    private Instant withdrawnAt;

    @Column(name = "source", nullable = false, length = 100)
    private String source;

    protected CustomerConsent() {
    }

    public CustomerConsent(
            UUID customerId, ConsentType type, Instant grantedAt, String source) {
        this.customerId = Objects.requireNonNull(customerId, "customerId is required");
        this.type = Objects.requireNonNull(type, "type is required");
        grant(grantedAt, source);
    }

    public void grant(Instant grantedAt, String source) {
        Instant occurredAt = Objects.requireNonNull(grantedAt, "grantedAt is required");
        String grantSource = requireSource(source);
        if (withdrawnAt != null && occurredAt.isBefore(withdrawnAt)) {
            throw new IllegalArgumentException("grantedAt cannot be before withdrawnAt");
        }
        this.source = grantSource;
        this.granted = true;
        this.grantedAt = occurredAt;
        this.withdrawnAt = null;
    }

    public void withdraw(Instant withdrawnAt, String source) {
        Instant occurredAt = Objects.requireNonNull(withdrawnAt, "withdrawnAt is required");
        String withdrawalSource = requireSource(source);
        if (!granted) {
            return;
        }
        if (grantedAt != null && occurredAt.isBefore(grantedAt)) {
            throw new IllegalArgumentException("withdrawnAt cannot be before grantedAt");
        }
        this.source = withdrawalSource;
        this.granted = false;
        this.withdrawnAt = occurredAt;
    }

    public boolean belongsToCustomer(UUID customerId) {
        return this.customerId.equals(customerId);
    }

    public UUID getCustomerId() { return customerId; }
    public ConsentType getType() { return type; }
    public boolean isGranted() { return granted; }
    public Instant getGrantedAt() { return grantedAt; }
    public Instant getWithdrawnAt() { return withdrawnAt; }
    public String getSource() { return source; }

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
