package com.ikal.ops.purchasing.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name="goods_receipts")
public class GoodsReceipt extends IkalScopedEntity {
    @Column(name="purchase_order_id",nullable=false,updatable=false) private UUID purchaseOrderId;
    @Column(name="storage_location_id",nullable=false,updatable=false) private UUID locationId;
    @Column(name="receipt_number",nullable=false,updatable=false,length=100) private String receiptNumber;
    @Enumerated(EnumType.STRING) @Column(name="status",nullable=false,updatable=false,length=20) private GoodsReceiptStatus status;
    @Column(name="supplier_delivery_reference") private String supplierDeliveryReference;
    @Column(name="received_at",nullable=false,updatable=false) private Instant receivedAt;
    @Column(name="received_by",nullable=false,updatable=false) private UUID receivedBy;
    @Column(name="total_quantity",nullable=false,updatable=false,precision=19,scale=4) private BigDecimal totalQuantity;
    protected GoodsReceipt() {}
    public GoodsReceipt(UUID companyId,UUID orderId,UUID locationId,String number,String supplierReference,Instant at,UUID actor,BigDecimal totalQuantity){super(companyId);this.purchaseOrderId=Objects.requireNonNull(orderId);this.locationId=Objects.requireNonNull(locationId);this.receiptNumber=Supplier.code(number);this.status=GoodsReceiptStatus.POSTED;this.supplierDeliveryReference=Supplier.optional(supplierReference);this.receivedAt=Objects.requireNonNull(at);this.receivedBy=Objects.requireNonNull(actor);this.totalQuantity=PurchaseOrderLine.quantity(totalQuantity,"totalQuantity");}
    public UUID getPurchaseOrderId(){return purchaseOrderId;} public UUID getLocationId(){return locationId;} public String getReceiptNumber(){return receiptNumber;} public GoodsReceiptStatus getStatus(){return status;} public String getSupplierDeliveryReference(){return supplierDeliveryReference;} public Instant getReceivedAt(){return receivedAt;} public UUID getReceivedBy(){return receivedBy;} public BigDecimal getTotalQuantity(){return totalQuantity;}
}
