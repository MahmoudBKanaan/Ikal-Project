package com.ikal.ops.delivery.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "delivery_command_receipts")
public class DeliveryCommandReceipt {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "ikal_company_id", nullable = false, updatable = false) private UUID companyId;
    @Column(name = "idempotency_key", nullable = false, updatable = false, length = 128) private String key;
    @Column(name = "operation", nullable = false, updatable = false, length = 80) private String operation;
    @Column(name = "request_fingerprint", nullable = false, updatable = false, length = 128) private String fingerprint;
    @Column(name = "resource_id", nullable = false, updatable = false) private UUID resourceId;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    protected DeliveryCommandReceipt() {}
    public DeliveryCommandReceipt(UUID companyId, String key, String operation, String fingerprint, UUID resourceId) {
        this.companyId = Objects.requireNonNull(companyId); this.key = Objects.requireNonNull(key);
        this.operation = Objects.requireNonNull(operation); this.fingerprint = Objects.requireNonNull(fingerprint);
        this.resourceId = Objects.requireNonNull(resourceId); this.createdAt = Instant.now();
    }
    public String getOperation() { return operation; }
    public String getFingerprint() { return fingerprint; }
    public UUID getResourceId() { return resourceId; }
}
