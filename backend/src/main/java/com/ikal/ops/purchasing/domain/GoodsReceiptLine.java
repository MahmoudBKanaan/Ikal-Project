package com.ikal.ops.purchasing.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.*;
import java.math.*;
import java.util.*;

@Entity
@Table(name="goods_receipt_lines")
public class GoodsReceiptLine extends IkalScopedEntity {
    @Column(name="goods_receipt_id",nullable=false,updatable=false) private UUID goodsReceiptId;
    @Column(name="purchase_order_line_id",nullable=false,updatable=false) private UUID purchaseOrderLineId;
    @Column(name="inventory_item_id",nullable=false,updatable=false) private UUID inventoryItemId;
    @Column(name="inventory_lot_id",updatable=false) private UUID inventoryLotId;
    @Column(name="quantity",nullable=false,updatable=false,precision=19,scale=4) private BigDecimal quantity;
    protected GoodsReceiptLine() {}
    public GoodsReceiptLine(UUID companyId,UUID receiptId,UUID poLineId,UUID itemId,UUID lotId,BigDecimal quantity){super(companyId);this.goodsReceiptId=Objects.requireNonNull(receiptId);this.purchaseOrderLineId=Objects.requireNonNull(poLineId);this.inventoryItemId=Objects.requireNonNull(itemId);this.inventoryLotId=lotId;this.quantity=PurchaseOrderLine.quantity(quantity,"quantity");}
    public UUID getGoodsReceiptId(){return goodsReceiptId;} public UUID getPurchaseOrderLineId(){return purchaseOrderLineId;} public UUID getInventoryItemId(){return inventoryItemId;} public UUID getInventoryLotId(){return inventoryLotId;} public BigDecimal getQuantity(){return quantity;}
}
