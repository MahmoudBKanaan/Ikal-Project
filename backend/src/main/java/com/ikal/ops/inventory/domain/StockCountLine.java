package com.ikal.ops.inventory.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "stock_count_lines")
public class StockCountLine extends IkalScopedEntity {
    @Column(name = "stock_count_id", nullable = false, updatable = false) private UUID stockCountId;
    @Column(name = "inventory_item_id", nullable = false, updatable = false) private UUID itemId;
    @Column(name = "inventory_lot_id", updatable = false) private UUID lotId;
    @Column(name = "expected_quantity", nullable = false, precision = 19, scale = 4) private BigDecimal expectedQuantity;
    @Column(name = "counted_quantity", nullable = false, precision = 19, scale = 4) private BigDecimal countedQuantity;
    @Column(name = "variance_quantity", nullable = false, precision = 19, scale = 4) private BigDecimal varianceQuantity;

    protected StockCountLine() {}

    public StockCountLine(UUID companyId, UUID countId, UUID itemId, UUID lotId,
            BigDecimal expected, BigDecimal counted) {
        super(companyId);
        this.stockCountId = Objects.requireNonNull(countId);
        this.itemId = Objects.requireNonNull(itemId);
        this.lotId = lotId;
        update(expected, counted);
    }

    public void recount(BigDecimal counted) { update(expectedQuantity, counted); }

    private void update(BigDecimal expected, BigDecimal counted) {
        this.expectedQuantity = InventoryItem.quantity(expected, true, "expectedQuantity");
        this.countedQuantity = InventoryItem.quantity(counted, true, "countedQuantity");
        this.varianceQuantity = this.countedQuantity.subtract(this.expectedQuantity);
    }

    public UUID getStockCountId() { return stockCountId; }
    public UUID getItemId() { return itemId; }
    public UUID getLotId() { return lotId; }
    public BigDecimal getExpectedQuantity() { return expectedQuantity; }
    public BigDecimal getCountedQuantity() { return countedQuantity; }
    public BigDecimal getVarianceQuantity() { return varianceQuantity; }
}
