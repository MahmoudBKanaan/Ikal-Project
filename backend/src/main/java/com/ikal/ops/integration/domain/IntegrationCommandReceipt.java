package com.ikal.ops.integration.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "integration_command_receipts")
public class IntegrationCommandReceipt {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "ikal_company_id", nullable = false, updatable = false)
    private UUID ikalCompanyId;

    @Column(name = "idempotency_key", nullable = false, updatable = false, length = 128)
    private String idempotencyKey;

    @Column(name = "operation", nullable = false, updatable = false, length = 100)
    private String operation;

    @Column(name = "request_fingerprint", nullable = false, updatable = false, length = 128)
    private String requestFingerprint;

    @Column(name = "resource_id", nullable = false, updatable = false)
    private UUID resourceId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected IntegrationCommandReceipt() { }

    public IntegrationCommandReceipt(UUID companyId, String key, String operation,
            String fingerprint, UUID resourceId, Instant createdAt) {
        this.ikalCompanyId = Objects.requireNonNull(companyId, "companyId is required");
        this.idempotencyKey = Objects.requireNonNull(key, "key is required");
        this.operation = Objects.requireNonNull(operation, "operation is required");
        this.requestFingerprint = Objects.requireNonNull(fingerprint, "fingerprint is required");
        this.resourceId = Objects.requireNonNull(resourceId, "resourceId is required");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
    }

    public String getOperation() { return operation; }
    public String getRequestFingerprint() { return requestFingerprint; }
    public UUID getResourceId() { return resourceId; }
}
