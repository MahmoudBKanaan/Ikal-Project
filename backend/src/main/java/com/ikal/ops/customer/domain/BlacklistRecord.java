package com.ikal.ops.customer.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import com.ikal.ops.security.ScopeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Scoped, evidenced, reversible customer restriction case (KB §29 BlacklistCase). */
@Entity
@Table(name = "customer_blacklist_records")
public class BlacklistRecord extends BaseEntity {
    private static final int MAX_CASE_NAME_LENGTH = 160;
    private static final int MAX_REASON_LENGTH = 2000;
    private static final int MAX_EVIDENCE_LENGTH = 4000;
    private static final Set<ScopeType> ALLOWED_SCOPES = Set.of(
            ScopeType.IKAL_COMPANY,
            ScopeType.LEGAL_ENTITY,
            ScopeType.BRAND,
            ScopeType.OUTLET,
            ScopeType.KITCHEN,
            ScopeType.DEPARTMENT,
            ScopeType.SALES_CHANNEL);

    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Column(name = "case_name", nullable = false, length = MAX_CASE_NAME_LENGTH)
    private String caseName;

    @Enumerated(EnumType.STRING)
    @Column(name = "scope_type", nullable = false, length = 32)
    private ScopeType scopeType;

    @Column(name = "scope_id", nullable = false)
    private UUID scopeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "reason_code", nullable = false, length = 50)
    private BlacklistReasonCode reasonCode;

    @Column(name = "reason", nullable = false, length = MAX_REASON_LENGTH)
    private String reason;

    @Column(name = "evidence", nullable = false, length = MAX_EVIDENCE_LENGTH)
    private String evidence;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private BlacklistStatus status;

    @Column(name = "starts_at")
    private Instant startsAt;

    @Column(name = "ends_at")
    private Instant endsAt;

    @Column(name = "reviewer_id")
    private UUID reviewerId;

    protected BlacklistRecord() {
    }

    public BlacklistRecord(
            UUID customerId,
            String caseName,
            ScopeType scopeType,
            UUID scopeId,
            BlacklistReasonCode reasonCode,
            String reason,
            String evidence,
            Instant startsAt,
            Instant endsAt,
            UUID createdBy) {
        this.customerId = Objects.requireNonNull(customerId, "customerId is required");
        this.caseName = requirePlainText(caseName, "caseName", MAX_CASE_NAME_LENGTH);
        this.scopeType = requireScopeType(scopeType);
        this.scopeId = Objects.requireNonNull(scopeId, "scopeId is required");
        this.reasonCode = Objects.requireNonNull(reasonCode, "reasonCode is required");
        this.reason = requirePlainText(reason, "reason", MAX_REASON_LENGTH);
        this.evidence = requirePlainText(evidence, "evidence", MAX_EVIDENCE_LENGTH);
        applyValidity(startsAt, endsAt);
        markCreated(Objects.requireNonNull(createdBy, "createdBy is required"));
        this.status = BlacklistStatus.DRAFT;
    }

    public void updateDraft(
            String caseName,
            ScopeType scopeType,
            UUID scopeId,
            BlacklistReasonCode reasonCode,
            String reason,
            String evidence,
            Instant startsAt,
            Instant endsAt,
            UUID actorId) {
        requireDraft();
        this.caseName = requirePlainText(caseName, "caseName", MAX_CASE_NAME_LENGTH);
        this.scopeType = requireScopeType(scopeType);
        this.scopeId = Objects.requireNonNull(scopeId, "scopeId is required");
        this.reasonCode = Objects.requireNonNull(reasonCode, "reasonCode is required");
        this.reason = requirePlainText(reason, "reason", MAX_REASON_LENGTH);
        this.evidence = requirePlainText(evidence, "evidence", MAX_EVIDENCE_LENGTH);
        applyValidity(startsAt, endsAt);
        markUpdated(Objects.requireNonNull(actorId, "actorId is required"));
    }

    public void activate(UUID reviewerId, Instant now) {
        Instant activatedAt = Objects.requireNonNull(now, "now is required");
        transitionTo(BlacklistStatus.ACTIVE);
        this.reviewerId = Objects.requireNonNull(reviewerId, "reviewerId is required");
        if (startsAt == null) {
            startsAt = activatedAt;
        }
        markUpdated(reviewerId);
    }

    public void expire(UUID actorId, Instant now) {
        Objects.requireNonNull(now, "now is required");
        transitionTo(BlacklistStatus.EXPIRED);
        if (endsAt == null || endsAt.isAfter(now)) {
            endsAt = now;
        }
        markUpdated(Objects.requireNonNull(actorId, "actorId is required"));
    }

    public void restore(UUID actorId) {
        transitionTo(BlacklistStatus.LIFTED);
        markUpdated(Objects.requireNonNull(actorId, "actorId is required"));
    }

    /** @deprecated Use {@link #restore(UUID)}. */
    public void lift(UUID actorId) {
        restore(actorId);
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public String getCaseName() {
        return caseName;
    }

    public ScopeType getScopeType() {
        return scopeType;
    }

    public UUID getScopeId() {
        return scopeId;
    }

    public BlacklistReasonCode getReasonCode() {
        return reasonCode;
    }

    public String getReason() {
        return reason;
    }

    public String getEvidence() {
        return evidence;
    }

    public BlacklistStatus getStatus() {
        return status;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public UUID getReviewerId() {
        return reviewerId;
    }

    public boolean isActive() {
        return status == BlacklistStatus.ACTIVE;
    }

    public boolean belongsToCustomer(UUID customerId) {
        return this.customerId.equals(customerId);
    }

    public boolean hasExactScope(ScopeType scopeType, UUID scopeId) {
        return this.scopeType == scopeType && this.scopeId.equals(scopeId);
    }

    public boolean restrictsOrderingAt(BlacklistOrderContext context, Instant now) {
        Objects.requireNonNull(context, "context is required");
        Objects.requireNonNull(now, "now is required");
        if (!status.mayRestrictOrdering()) {
            return false;
        }
        if (startsAt != null && now.isBefore(startsAt)) {
            return false;
        }
        if (endsAt != null && !now.isBefore(endsAt)) {
            return false;
        }
        return context.matchesExactScope(scopeType, scopeId);
    }

    private void requireDraft() {
        if (status != BlacklistStatus.DRAFT) {
            throw new IllegalStateException(
                    "Blacklist record cannot be edited in status " + status);
        }
    }

    private void transitionTo(BlacklistStatus target) {
        Objects.requireNonNull(target, "target status is required");
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException(
                    "Blacklist record cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    private void applyValidity(Instant startsAt, Instant endsAt) {
        if (startsAt != null && endsAt != null && !endsAt.isAfter(startsAt)) {
            throw new IllegalArgumentException("endsAt must be after startsAt");
        }
        this.startsAt = startsAt;
        this.endsAt = endsAt;
    }

    private static ScopeType requireScopeType(ScopeType scopeType) {
        Objects.requireNonNull(scopeType, "scopeType is required");
        if (!ALLOWED_SCOPES.contains(scopeType)) {
            throw new IllegalArgumentException("scopeType is invalid");
        }
        return scopeType;
    }

    private static String requirePlainText(String value, String field, int maxLength) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(field + " is required");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength
                || normalized.chars().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }
}
