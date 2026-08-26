package com.ikal.ops.inventory.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Immutable ledger entry. The database also rejects UPDATE and DELETE. */
@Entity
@Table(name = "stock_movements")
public class StockMovement {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @Column(name = "id", nullable = false, updatable = false)
  private UUID id;

  @Column(name = "ikal_company_id", nullable = false, updatable = false)
  private UUID companyId;

  @Column(name = "inventory_item_id", nullable = false, updatable = false)
  private UUID itemId;

  @Column(name = "storage_location_id", nullable = false, updatable = false)
  private UUID locationId;

  @Column(name = "inventory_lot_id", updatable = false)
  private UUID lotId;

  @Enumerated(EnumType.STRING)
  @Column(name = "movement_type", nullable = false, updatable = false, length = 30)
  private StockMovementType type;

  @Column(name = "quantity_delta", nullable = false, updatable = false, precision = 19, scale = 4)
  private BigDecimal quantityDelta;

  @Column(name = "source_type", nullable = false, updatable = false, length = 60)
  private String sourceType;

  @Column(name = "source_id", updatable = false)
  private UUID sourceId;

  @Column(name = "transfer_id", updatable = false)
  private UUID transferId;

  @Column(name = "reason", updatable = false, length = 1000)
  private String reason;

  @Column(name = "occurred_at", nullable = false, updatable = false)
  private Instant occurredAt;

  @Column(name = "actor_user_id", nullable = false, updatable = false)
  private UUID actorUserId;

  @Column(name = "idempotency_key", nullable = false, updatable = false, length = 128)
  private String idempotencyKey;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  protected StockMovement() {}

  public StockMovement(
      UUID companyId,
      UUID itemId,
      UUID locationId,
      UUID lotId,
      StockMovementType type,
      BigDecimal quantityDelta,
      String sourceType,
      UUID sourceId,
      UUID transferId,
      String reason,
      Instant occurredAt,
      UUID actor,
      String key) {
    this.companyId = Objects.requireNonNull(companyId);
    this.itemId = Objects.requireNonNull(itemId);
    this.locationId = Objects.requireNonNull(locationId);
    this.lotId = lotId;
    this.type = Objects.requireNonNull(type);
    if (quantityDelta == null
        || quantityDelta.signum() == 0
        || quantityDelta.scale() > 4
        || !type.accepts(StockMovementType.BigDecimalSign.of(quantityDelta.signum()))) {
      throw new IllegalArgumentException("quantityDelta is invalid for movement type " + type);
    }
    this.quantityDelta = quantityDelta.setScale(4, RoundingMode.UNNECESSARY);
    this.sourceType = InventoryItem.text(sourceType, "sourceType");
    this.sourceId = sourceId;
    this.transferId = transferId;
    this.reason = reason == null ? null : InventoryItem.text(reason, "reason");
    this.occurredAt = Objects.requireNonNull(occurredAt);
    this.actorUserId = Objects.requireNonNull(actor);
    this.idempotencyKey = Objects.requireNonNull(key);
    this.createdAt = occurredAt;
  }

  public UUID getId() {
    return id;
  }

  public UUID getCompanyId() {
    return companyId;
  }

  public UUID getItemId() {
    return itemId;
  }

  public UUID getLocationId() {
    return locationId;
  }

  public UUID getLotId() {
    return lotId;
  }

  public StockMovementType getType() {
    return type;
  }

  public BigDecimal getQuantityDelta() {
    return quantityDelta;
  }

  public String getSourceType() {
    return sourceType;
  }

  public UUID getSourceId() {
    return sourceId;
  }

  public UUID getTransferId() {
    return transferId;
  }

  public String getReason() {
    return reason;
  }

  public Instant getOccurredAt() {
    return occurredAt;
  }

  public UUID getActorUserId() {
    return actorUserId;
  }
}
