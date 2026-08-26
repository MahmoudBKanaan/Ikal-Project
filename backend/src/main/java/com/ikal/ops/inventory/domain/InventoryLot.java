package com.ikal.ops.inventory.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "inventory_lots")
public class InventoryLot extends IkalScopedEntity {
  @Column(name = "inventory_item_id", nullable = false, updatable = false)
  private UUID inventoryItemId;

  @Column(name = "lot_number", nullable = false, updatable = false, length = 120)
  private String lotNumber;

  @Column(name = "expiry_date")
  private LocalDate expiryDate;

  @Column(name = "supplier_id")
  private UUID supplierId;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 20)
  private InventoryLotStatus status;

  protected InventoryLot() {}

  public InventoryLot(
      UUID companyId, UUID itemId, String lotNumber, LocalDate expiryDate, UUID supplierId) {
    super(companyId);
    this.inventoryItemId = java.util.Objects.requireNonNull(itemId);
    this.lotNumber = InventoryItem.text(lotNumber, "lotNumber");
    this.expiryDate = expiryDate;
    this.supplierId = supplierId;
    this.status = InventoryLotStatus.ACTIVE;
  }

  public void update(LocalDate expiryDate, UUID supplierId, InventoryLotStatus status) {
    this.expiryDate = expiryDate;
    this.supplierId = supplierId;
    this.status = java.util.Objects.requireNonNull(status, "status is required");
  }

  public UUID getInventoryItemId() {
    return inventoryItemId;
  }

  public String getLotNumber() {
    return lotNumber;
  }

  public LocalDate getExpiryDate() {
    return expiryDate;
  }

  public UUID getSupplierId() {
    return supplierId;
  }

  public InventoryLotStatus getStatus() {
    return status;
  }
}
