package com.ikal.ops.complaint.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Immutable complaint status transition evidence. */
@Entity
@Table(name = "complaint_status_history")
public class ComplaintStatusHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "complaint_id", nullable = false, updatable = false)
    private UUID complaintId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", nullable = false, updatable = false, length = 50)
    private ComplaintStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, updatable = false, length = 50)
    private ComplaintStatus toStatus;

    @Column(name = "changed_by", updatable = false)
    private UUID changedBy;

    @Column(name = "reason", updatable = false, length = 1000)
    private String reason;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ComplaintStatusHistory() {
    }

    public ComplaintStatusHistory(
            UUID complaintId,
            ComplaintStatus fromStatus,
            ComplaintStatus toStatus,
            UUID changedBy,
            String reason,
            Instant changedAt) {
        this.complaintId = Objects.requireNonNull(complaintId, "complaintId is required");
        this.fromStatus = Objects.requireNonNull(fromStatus, "fromStatus is required");
        this.toStatus = Objects.requireNonNull(toStatus, "toStatus is required");
        if (this.fromStatus == this.toStatus) {
            throw new IllegalArgumentException("fromStatus and toStatus must differ");
        }
        this.changedBy = changedBy;
        this.reason = normalizeReason(reason);
        this.changedAt = Objects.requireNonNull(changedAt, "changedAt is required");
        this.createdAt = this.changedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getComplaintId() {
        return complaintId;
    }

    public ComplaintStatus getFromStatus() {
        return fromStatus;
    }

    public ComplaintStatus getToStatus() {
        return toStatus;
    }

    public UUID getChangedBy() {
        return changedBy;
    }

    public String getReason() {
        return reason;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    private static String normalizeReason(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
