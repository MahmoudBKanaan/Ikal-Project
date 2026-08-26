package com.ikal.ops.hr.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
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

/** Employee-owned, management-reviewed request defined by SKB v3 section 25.3. */
@Entity
@Table(name = "hr_requests")
public class HRRequest extends IkalScopedEntity {
    @Column(name = "employee_id", nullable = false, updatable = false)
    private UUID employeeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, updatable = false, length = 40)
    private HRRequestType type;

    @Column(name = "title", nullable = false, updatable = false, length = 255)
    private String title;

    @Column(name = "description", nullable = false, updatable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private HRRequestStatus status;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "decision_reason", length = 2000)
    private String decisionReason;

    protected HRRequest() {
    }

    public HRRequest(UUID ikalCompanyId, UUID employeeId, HRRequestType type,
            String title, String description) {
        super(ikalCompanyId);
        this.employeeId = Objects.requireNonNull(employeeId, "employeeId is required");
        this.type = Objects.requireNonNull(type, "type is required");
        this.title = requireText(title, "title", 255);
        this.description = requireText(description, "description", 5000);
        this.status = HRRequestStatus.PENDING;
    }

    public void approve(UUID reviewerId, String reason, Instant occurredAt) {
        review(HRRequestStatus.APPROVED, reviewerId, reason, occurredAt);
    }

    public void reject(UUID reviewerId, String reason, Instant occurredAt) {
        review(HRRequestStatus.REJECTED, reviewerId, reason, occurredAt);
    }

    public void approve(UUID reviewerId, Instant occurredAt) { approve(reviewerId, "Approved", occurredAt); }
    public void reject(UUID reviewerId, Instant occurredAt) { reject(reviewerId, "Rejected", occurredAt); }

    public void cancel() {
        if (status == HRRequestStatus.CANCELLED) return;
        if (status != HRRequestStatus.PENDING) {
            throw new IllegalStateException("only a pending HR request can be cancelled");
        }
        status = HRRequestStatus.CANCELLED;
    }

    public UUID getEmployeeId() { return employeeId; }
    public HRRequestType getType() { return type; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public HRRequestStatus getStatus() { return status; }
    public UUID getReviewedBy() { return reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }
    public String getDecisionReason() { return decisionReason; }

    private void review(HRRequestStatus target, UUID reviewerId, String reason, Instant occurredAt) {
        if (status != HRRequestStatus.PENDING) {
            throw new IllegalStateException("only a pending HR request can be reviewed");
        }
        reviewedBy = Objects.requireNonNull(reviewerId, "reviewerId is required");
        reviewedAt = Objects.requireNonNull(occurredAt, "reviewedAt is required");
        decisionReason = requireText(reason, "reason", 2000);
        status = target;
    }

    private static String requireText(String value, String field, int maximumLength) {
        if (!StringUtils.hasText(value)) throw new IllegalArgumentException(field + " is required");
        if (value.codePointCount(0, value.length()) > maximumLength
                || value.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(value)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return value;
    }
}
