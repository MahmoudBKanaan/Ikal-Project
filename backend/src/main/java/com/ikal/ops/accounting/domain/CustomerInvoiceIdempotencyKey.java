package com.ikal.ops.accounting.domain;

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
@Table(name = "customer_invoice_idempotency_keys")
public class CustomerInvoiceIdempotencyKey {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "ikal_company_id", nullable = false, updatable = false)
    private UUID ikalCompanyId;
    @Column(name = "actor_user_id", nullable = false, updatable = false)
    private UUID actorUserId;
    @Column(name = "idempotency_key", nullable = false, updatable = false, length = 128)
    private String idempotencyKey;
    @Column(name = "order_id", nullable = false, updatable = false)
    private UUID orderId;
    @Column(name = "invoice_id", nullable = false, updatable = false)
    private UUID invoiceId;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected CustomerInvoiceIdempotencyKey() {
    }

    public CustomerInvoiceIdempotencyKey(UUID ikalCompanyId, UUID actorUserId, String idempotencyKey,
            UUID orderId, UUID invoiceId) {
        this.ikalCompanyId = Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        this.actorUserId = Objects.requireNonNull(actorUserId, "actorUserId is required");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey is required");
        this.orderId = Objects.requireNonNull(orderId, "orderId is required");
        this.invoiceId = Objects.requireNonNull(invoiceId, "invoiceId is required");
        this.createdAt = Instant.now();
    }

    public UUID getOrderId() { return orderId; }
    public UUID getInvoiceId() { return invoiceId; }
}
