package com.ikal.ops.notification.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification_command_receipts")
public class NotificationCommandReceipt {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "ikal_company_id", nullable = false, updatable = false) private UUID companyId;
    @Column(name = "idempotency_key", nullable = false, updatable = false, length = 128) private String key;
    @Column(name = "operation", nullable = false, updatable = false, length = 100) private String operation;
    @Column(name = "request_fingerprint", nullable = false, updatable = false, length = 128) private String fingerprint;
    @Column(name = "resource_id", nullable = false, updatable = false) private UUID resourceId;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected NotificationCommandReceipt() {}
    public NotificationCommandReceipt(UUID companyId, String key, String operation,
            String fingerprint, UUID resourceId, Instant createdAt) {
        this.companyId = companyId; this.key = key; this.operation = operation;
        this.fingerprint = fingerprint; this.resourceId = resourceId; this.createdAt = createdAt;
    }
    public String getOperation() { return operation; }
    public String getFingerprint() { return fingerprint; }
    public UUID getResourceId() { return resourceId; }
}
