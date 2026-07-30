package com.ikal.ops.complaint.domain;

import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Immutable reply evidence for a complaint conversation. */
@Entity
@Table(name = "complaint_replies")
public class ComplaintReply {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "complaint_id", nullable = false, updatable = false)
    private UUID complaintId;

    @Column(name = "author_user_id", nullable = false, updatable = false)
    private UUID authorUserId;

    @Column(name = "body", nullable = false, updatable = false, columnDefinition = "TEXT")
    private String body;

    @Column(name = "customer_visible", nullable = false, updatable = false)
    private boolean customerVisible;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ComplaintReply() {
    }

    public ComplaintReply(
            UUID complaintId,
            UUID authorUserId,
            String body,
            boolean customerVisible,
            Instant createdAt) {
        this.complaintId = Objects.requireNonNull(complaintId, "complaintId is required");
        this.authorUserId = Objects.requireNonNull(authorUserId, "authorUserId is required");
        this.body = requireBody(body);
        this.customerVisible = customerVisible;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
    }

    public UUID getId() { return id; }
    public UUID getComplaintId() { return complaintId; }
    public UUID getAuthorUserId() { return authorUserId; }
    public String getBody() { return body; }
    public boolean isCustomerVisible() { return customerVisible; }
    public Instant getCreatedAt() { return createdAt; }

    private static String requireBody(String value) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException("body is required");
        }
        if (value.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(value)) {
            throw new IllegalArgumentException("body is invalid");
        }
        if (value.codePointCount(0, value.length()) > 4000) {
            throw new IllegalArgumentException("body is invalid");
        }
        return value;
    }
}
