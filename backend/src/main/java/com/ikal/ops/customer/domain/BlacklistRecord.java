package com.ikal.ops.customer.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Customer blacklist evidence record defined by SKB v3 section 22.7. */
@Entity
@Table(name = "customer_blacklist_records")
public class BlacklistRecord extends BaseEntity {
    private static final int MAX_REASON_LENGTH = 2000;

    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Column(name = "reason", nullable = false, updatable = false, length = MAX_REASON_LENGTH)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private BlacklistStatus status;

    protected BlacklistRecord() {
    }

    public BlacklistRecord(UUID customerId, String reason, UUID createdBy) {
        this.customerId = Objects.requireNonNull(customerId, "customerId is required");
        this.reason = requireReason(reason);
        markCreated(Objects.requireNonNull(createdBy, "createdBy is required"));
        this.status = BlacklistStatus.ACTIVE;
    }

    public void lift(UUID actorId) {
        transitionTo(BlacklistStatus.LIFTED);
        markUpdated(Objects.requireNonNull(actorId, "actorId is required"));
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public String getReason() {
        return reason;
    }

    public BlacklistStatus getStatus() {
        return status;
    }

    public boolean isActive() {
        return status == BlacklistStatus.ACTIVE;
    }

    public boolean belongsToCustomer(UUID customerId) {
        return this.customerId.equals(customerId);
    }

    private void transitionTo(BlacklistStatus target) {
        Objects.requireNonNull(target, "target status is required");
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException(
                    "Blacklist record cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    private static String requireReason(String value) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException("reason is required");
        }
        String normalized = value.trim();
        if (normalized.length() > MAX_REASON_LENGTH
                || normalized.chars().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException("reason is invalid");
        }
        return normalized;
    }
}
