package com.ikal.ops.customer.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Export, deletion, or anonymization request owned by one customer. */
@Entity
@Table(name = "customer_privacy_requests")
public class PrivacyRequest extends BaseEntity {
    private static final int MAX_TEXT_LENGTH = 2000;

    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "request_type", nullable = false, updatable = false, length = 40)
    private PrivacyRequestType requestType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 40)
    private PrivacyRequestStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome", length = 40)
    private PrivacyRequestOutcome outcome;

    @Column(name = "notes", length = MAX_TEXT_LENGTH)
    private String notes;

    @Column(name = "resolution_notes", length = MAX_TEXT_LENGTH)
    private String resolutionNotes;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "resolved_by")
    private UUID resolvedBy;

    protected PrivacyRequest() {
    }

    public PrivacyRequest(UUID customerId, PrivacyRequestType requestType, String notes, UUID actorId) {
        this.customerId = Objects.requireNonNull(customerId, "customerId is required");
        this.requestType = Objects.requireNonNull(requestType, "requestType is required");
        this.notes = optionalText(notes);
        this.status = PrivacyRequestStatus.SUBMITTED;
        Instant now = Instant.now();
        this.submittedAt = now;
        markCreated(Objects.requireNonNull(actorId, "actorId is required"));
    }

    public void resolve(
            PrivacyRequestOutcome outcome,
            String reason,
            String resolutionNotes,
            boolean auditAcknowledged,
            Long expectedVersion,
            UUID actorId) {
        if (!auditAcknowledged) {
            throw BusinessRuleException.forMessageKey("business.privacy.audit_required");
        }
        long currentVersion = getVersion() == null ? 0L : getVersion();
        if (expectedVersion == null || currentVersion != expectedVersion) {
            throw new jakarta.persistence.OptimisticLockException("Resource version is stale");
        }
        PrivacyRequestOutcome approved = Objects.requireNonNull(outcome, "outcome is required");
        requireReason(reason);
        PrivacyRequestStatus target = approved.resultingStatus();
        if (!status.canTransitionTo(target)) {
            throw BusinessRuleException.invalidTransition();
        }
        this.outcome = approved;
        this.status = target;
        this.resolutionNotes = optionalText(resolutionNotes);
        this.resolvedAt = Instant.now();
        this.resolvedBy = Objects.requireNonNull(actorId, "actorId is required");
        markUpdated(actorId);
    }

    public boolean belongsToCustomer(UUID customerId) {
        return this.customerId.equals(customerId);
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public PrivacyRequestType getRequestType() {
        return requestType;
    }

    public PrivacyRequestStatus getStatus() {
        return status;
    }

    public PrivacyRequestOutcome getOutcome() {
        return outcome;
    }

    public String getNotes() {
        return notes;
    }

    public String getResolutionNotes() {
        return resolutionNotes;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public UUID getResolvedBy() {
        return resolvedBy;
    }

    private static String requireReason(String value) {
        if (!StringUtils.hasText(value) || value.trim().length() < 3) {
            throw new IllegalArgumentException("reason is required");
        }
        return requireSafeText(value, "reason");
    }

    private static String optionalText(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return requireSafeText(value, "notes");
    }

    private static String requireSafeText(String value, String field) {
        String normalized = value.trim();
        if (normalized.length() > MAX_TEXT_LENGTH
                || normalized.chars().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }
}
