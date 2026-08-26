package com.ikal.ops.order.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "management_order_command_receipts")
public class ManagementOrderCommandReceipt {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "ikal_company_id", nullable = false, updatable = false)
    private UUID companyId;

    @Column(name = "idempotency_key", nullable = false, updatable = false, length = 128)
    private String key;

    @Column(name = "request_fingerprint", nullable = false, updatable = false, length = 64)
    private String fingerprint;

    @Column(name = "order_id", nullable = false, updatable = false)
    private UUID orderId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ManagementOrderCommandReceipt() {
    }

    public ManagementOrderCommandReceipt(
            UUID companyId, String key, String fingerprint, UUID orderId, Instant createdAt) {
        this.companyId = companyId;
        this.key = key;
        this.fingerprint = fingerprint;
        this.orderId = orderId;
        this.createdAt = createdAt;
    }

    public String getFingerprint() { return fingerprint; }
    public UUID getOrderId() { return orderId; }
}
