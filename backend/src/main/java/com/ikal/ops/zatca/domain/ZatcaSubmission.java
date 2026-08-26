package com.ikal.ops.zatca.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "zatca_submissions")
public class ZatcaSubmission extends IkalScopedEntity {
    @Column(name = "invoice_id", nullable = false, updatable = false)
    private UUID invoiceId;
    @Column(name = "zatca_profile_id", nullable = false, updatable = false)
    private UUID zatcaProfileId;
    @Column(name = "payload_sha256", nullable = false, length = 64)
    private String payloadSha256;
    @Column(name = "status", nullable = false, length = 40)
    private String status;
    @Column(name = "outcome", length = 40)
    private String outcome;
    @Column(name = "external_reference", length = 255)
    private String externalReference;
    @Column(name = "request_metadata")
    private String requestMetadata;
    @Column(name = "response_metadata")
    private String responseMetadata;
    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;
    @Column(name = "next_retry_at")
    private Instant nextRetryAt;

    protected ZatcaSubmission() {
    }

    public ZatcaSubmission(UUID companyId, UUID invoiceId, UUID zatcaProfileId, String payloadSha256) {
        super(companyId);
        this.invoiceId = Objects.requireNonNull(invoiceId, "invoiceId is required");
        this.zatcaProfileId = Objects.requireNonNull(zatcaProfileId, "zatcaProfileId is required");
        this.payloadSha256 = payloadSha256;
        this.status = "REQUESTED";
        this.attemptCount = 1;
    }

    public void applyOutcome(String status, String outcome, String externalReference,
            String sanitizedResponse) {
        if (!"REQUESTED".equals(this.status)) {
            throw new IllegalStateException("only a requested submission can receive a simulator result");
        }
        this.status = status;
        this.outcome = outcome;
        this.externalReference = externalReference;
        this.responseMetadata = sanitizedResponse;
    }

    public void markRetryable(Instant nextRetryAt, String sanitizedResponse) {
        if (!"REQUESTED".equals(status)) {
            throw new IllegalStateException("only a requested submission can be delayed");
        }
        this.status = "RETRYABLE_FAILURE";
        this.outcome = "retryable_failure";
        this.nextRetryAt = nextRetryAt;
        this.responseMetadata = sanitizedResponse;
    }

    public void retry() {
        if (!"RETRYABLE_FAILURE".equals(status) && !"TIMEOUT".equals(status)) {
            throw new IllegalStateException("only delayed or timed-out submissions can be retried");
        }
        status = "REQUESTED";
        outcome = null;
        nextRetryAt = null;
        responseMetadata = null;
        attemptCount = Math.addExact(attemptCount, 1);
    }

    public UUID getInvoiceId() { return invoiceId; }
    public UUID getZatcaProfileId() { return zatcaProfileId; }
    public String getPayloadSha256() { return payloadSha256; }
    public String getStatus() { return status; }
    public String getOutcome() { return outcome; }
    public String getExternalReference() { return externalReference; }
    public String getRequestMetadata() { return requestMetadata; }
    public String getResponseMetadata() { return responseMetadata; }
    public int getAttemptCount() { return attemptCount; }
    public Instant getNextRetryAt() { return nextRetryAt; }

    public void assignRequestMetadata(String requestMetadata) {
        this.requestMetadata = requestMetadata;
    }
}
