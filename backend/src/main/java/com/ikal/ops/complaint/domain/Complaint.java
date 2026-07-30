package com.ikal.ops.complaint.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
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

/** Customer or guest complaint aggregate defined by SKB v3 section 22.6. */
@Entity
@Table(name = "complaints")
public class Complaint extends BaseEntity {
    @Column(name = "customer_id", updatable = false)
    private UUID customerId;

    @Column(name = "order_id", updatable = false)
    private UUID orderId;

    @Column(name = "brand_id", nullable = false, updatable = false)
    private UUID brandId;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 50)
    private ComplaintCategory category;

    @Column(name = "subject", nullable = false, length = 255)
    private String subject;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "normalized_search_text", nullable = false, columnDefinition = "TEXT")
    private String normalizedSearchText;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private ComplaintStatus status;

    @Column(name = "assigned_to")
    private UUID assignedTo;

    @Column(name = "closed_at")
    private Instant closedAt;

    protected Complaint() {
    }

    public Complaint(
            UUID customerId,
            UUID orderId,
            UUID brandId,
            ComplaintCategory category,
            String subject,
            String description) {
        this.customerId = customerId;
        this.orderId = orderId;
        this.brandId = Objects.requireNonNull(brandId, "brandId is required");
        this.category = Objects.requireNonNull(category, "category is required");
        this.subject = requireText(subject, "subject", 255);
        this.description = requireText(description, "description", 4000);
        refreshNormalizedSearchText();
        this.status = ComplaintStatus.OPEN;
    }

    public void updateDetails(
            ComplaintCategory category, String subject, String description) {
        if (status == ComplaintStatus.CLOSED) {
            throw new IllegalStateException("closed complaint cannot be updated");
        }
        ComplaintCategory validatedCategory = Objects.requireNonNull(
                category, "category is required");
        String validatedSubject = requireText(subject, "subject", 255);
        String validatedDescription = requireText(description, "description", 4000);
        this.category = validatedCategory;
        this.subject = validatedSubject;
        this.description = validatedDescription;
        refreshNormalizedSearchText();
    }

    public void assignTo(UUID assigneeId) {
        if (status == ComplaintStatus.CLOSED) {
            throw new IllegalStateException("closed complaint cannot be assigned");
        }
        this.assignedTo = Objects.requireNonNull(assigneeId, "assigneeId is required");
    }

    public void unassign() {
        if (status == ComplaintStatus.CLOSED) {
            throw new IllegalStateException("closed complaint cannot be assigned");
        }
        this.assignedTo = null;
    }

    public void transitionTo(ComplaintStatus target, Instant occurredAt) {
        ComplaintStatus next = Objects.requireNonNull(target, "target status is required");
        Instant transitionTime = Objects.requireNonNull(occurredAt, "occurredAt is required");
        if (!status.canTransitionTo(next)) {
            throw new IllegalStateException(
                    "Complaint cannot transition from " + status + " to " + next);
        }
        if (status == next) {
            return;
        }
        if (next == ComplaintStatus.CLOSED
                && createdAt != null && transitionTime.isBefore(createdAt)) {
            throw new IllegalArgumentException("closedAt cannot be before createdAt");
        }
        status = next;
        closedAt = next == ComplaintStatus.CLOSED ? transitionTime : null;
    }

    public UUID getCustomerId() { return customerId; }
    public boolean belongsToCustomer(UUID candidateCustomerId) {
        return customerId != null && customerId.equals(candidateCustomerId);
    }
    public boolean isGuestComplaint() { return customerId == null; }
    public UUID getOrderId() { return orderId; }
    public boolean isLinkedToOrder(UUID candidateOrderId) {
        return orderId != null && orderId.equals(candidateOrderId);
    }
    public UUID getBrandId() { return brandId; }
    public boolean belongsToBrand(UUID candidateBrandId) {
        return brandId.equals(candidateBrandId);
    }
    public ComplaintCategory getCategory() { return category; }
    public String getSubject() { return subject; }
    public String getDescription() { return description; }
    public String getNormalizedSearchText() { return normalizedSearchText; }
    public ComplaintStatus getStatus() { return status; }
    public UUID getAssignedTo() { return assignedTo; }
    public Instant getClosedAt() { return closedAt; }

    public void refreshNormalizedSearchText() {
        normalizedSearchText = ArabicSearchNormalizer.normalizeForSearch(
                subject + " " + description);
    }

    private static String requireText(String value, String field, int maximumLength) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(field + " is required");
        }
        if (value.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(value)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        if (value.codePointCount(0, value.length()) > maximumLength) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return value;
    }
}
