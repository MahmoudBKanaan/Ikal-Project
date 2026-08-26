package com.ikal.ops.purchasing.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.*;
import java.math.*;
import java.util.*;

@Entity
@Table(name="purchase_order_lines")
public class PurchaseOrderLine extends IkalScopedEntity {
    @Column(name="purchase_order_id",nullable=false,updatable=false) private UUID purchaseOrderId;
    @Column(name="inventory_item_id",nullable=false) private UUID inventoryItemId;
    @Column(name="line_number",nullable=false) private int lineNumber;
    @Column(name="quantity",nullable=false,precision=19,scale=4) private BigDecimal quantity;
    @Column(name="received_quantity",nullable=false,precision=19,scale=4) private BigDecimal receivedQuantity;
    @Column(name="unit_price",nullable=false,precision=19,scale=4) private BigDecimal unitPrice;
    @Column(name="tax_rate",nullable=false,precision=7,scale=4) private BigDecimal taxRate;
    @Column(name="subtotal",nullable=false,precision=19,scale=2) private BigDecimal subtotal;
    @Column(name="tax_amount",nullable=false,precision=19,scale=2) private BigDecimal taxAmount;
    @Column(name="total",nullable=false,precision=19,scale=2) private BigDecimal total;

    protected PurchaseOrderLine() {}
    public PurchaseOrderLine(UUID companyId,UUID orderId,UUID itemId,int lineNumber,BigDecimal quantity,BigDecimal unitPrice,BigDecimal taxRate){super(companyId);this.purchaseOrderId=Objects.requireNonNull(orderId);this.receivedQuantity=BigDecimal.ZERO.setScale(4);update(itemId,lineNumber,quantity,unitPrice,taxRate);}
    public void update(UUID itemId,int lineNumber,BigDecimal quantity,BigDecimal unitPrice,BigDecimal taxRate){if(receivedQuantity!=null&&receivedQuantity.signum()!=0)throw new IllegalStateException("received purchase order lines cannot be updated");this.inventoryItemId=Objects.requireNonNull(itemId);if(lineNumber<1)throw new IllegalArgumentException("lineNumber must be positive");this.lineNumber=lineNumber;this.quantity=quantity(quantity,"quantity");this.unitPrice=quantity(unitPrice,"unitPrice",true);this.taxRate=rate(taxRate);this.subtotal=this.quantity.multiply(this.unitPrice).setScale(2,RoundingMode.HALF_UP);this.taxAmount=this.subtotal.multiply(this.taxRate).divide(new BigDecimal("100"),2,RoundingMode.HALF_UP);this.total=this.subtotal.add(this.taxAmount);}
    public void receive(BigDecimal amount){BigDecimal value=quantity(amount,"received quantity");if(receivedQuantity.add(value).compareTo(quantity)>0)throw new IllegalStateException("receipt exceeds ordered quantity");receivedQuantity=receivedQuantity.add(value);}
    public boolean isFullyReceived(){return receivedQuantity.compareTo(quantity)==0;}
    public static BigDecimal quantity(BigDecimal value,String field){return quantity(value,field,false);} private static BigDecimal quantity(BigDecimal value,String field,boolean zero){if(value==null||value.scale()>4||(zero?value.signum()<0:value.signum()<=0))throw new IllegalArgumentException(field+" is invalid");return value.setScale(4,RoundingMode.UNNECESSARY);} private static BigDecimal rate(BigDecimal value){if(value==null||value.signum()<0||value.scale()>4||value.compareTo(new BigDecimal("100"))>0)throw new IllegalArgumentException("taxRate is invalid");return value.setScale(4,RoundingMode.UNNECESSARY);}
    public UUID getPurchaseOrderId(){return purchaseOrderId;} public UUID getInventoryItemId(){return inventoryItemId;} public int getLineNumber(){return lineNumber;} public BigDecimal getQuantity(){return quantity;} public BigDecimal getReceivedQuantity(){return receivedQuantity;} public BigDecimal getUnitPrice(){return unitPrice;} public BigDecimal getTaxRate(){return taxRate;} public BigDecimal getSubtotal(){return subtotal;} public BigDecimal getTaxAmount(){return taxAmount;} public BigDecimal getTotal(){return total;}
}
