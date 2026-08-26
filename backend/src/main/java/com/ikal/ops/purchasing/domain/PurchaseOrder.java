package com.ikal.ops.purchasing.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name="purchase_orders")
public class PurchaseOrder extends IkalScopedEntity {
    @Column(name="legal_entity_id",nullable=false,updatable=false) private UUID legalEntityId;
    @Column(name="supplier_id",nullable=false) private UUID supplierId;
    @Column(name="order_number",nullable=false,length=100) private String orderNumber;
    @Enumerated(EnumType.STRING) @Column(name="status",nullable=false,length=30) private PurchaseOrderStatus status;
    @Column(name="currency",nullable=false,length=3) private String currency;
    @Column(name="subtotal",nullable=false,precision=19,scale=2) private BigDecimal subtotal;
    @Column(name="tax_total",nullable=false,precision=19,scale=2) private BigDecimal taxTotal;
    @Column(name="grand_total",nullable=false,precision=19,scale=2) private BigDecimal grandTotal;
    @Column(name="order_date",nullable=false) private LocalDate orderDate;
    @Column(name="expected_date") private LocalDate expectedDate;
    @Column(name="notes",length=2000) private String notes;
    @Column(name="submitted_by") private UUID submittedBy; @Column(name="submitted_at") private Instant submittedAt;
    @Column(name="approved_by") private UUID approvedBy; @Column(name="approved_at") private Instant approvedAt;
    @Column(name="canceled_by") private UUID canceledBy; @Column(name="canceled_at") private Instant canceledAt; @Column(name="cancellation_reason",length=1000) private String cancellationReason;

    protected PurchaseOrder() {}
    public PurchaseOrder(UUID companyId,UUID legalEntityId,UUID supplierId,String number,String currency,LocalDate orderDate,LocalDate expectedDate,String notes){super(companyId);this.legalEntityId=Objects.requireNonNull(legalEntityId);this.status=PurchaseOrderStatus.DRAFT;updateDraft(supplierId,number,currency,orderDate,expectedDate,notes,BigDecimal.ZERO,BigDecimal.ZERO);}
    public void updateDraft(UUID supplierId,String number,String currency,LocalDate orderDate,LocalDate expectedDate,String notes,BigDecimal subtotal,BigDecimal taxTotal){if(status!=PurchaseOrderStatus.DRAFT)throw new IllegalStateException("only draft purchase orders can be updated");this.supplierId=Objects.requireNonNull(supplierId);this.orderNumber=Supplier.code(number);this.currency=Supplier.text(currency,"currency").toUpperCase(Locale.ROOT);if(!this.currency.matches("[A-Z]{3}"))throw new IllegalArgumentException("currency is invalid");this.orderDate=Objects.requireNonNull(orderDate);if(expectedDate!=null&&expectedDate.isBefore(orderDate))throw new IllegalArgumentException("expectedDate cannot precede orderDate");this.expectedDate=expectedDate;this.notes=Supplier.optional(notes);setTotals(subtotal,taxTotal);}
    public void setTotals(BigDecimal subtotal,BigDecimal taxTotal){this.subtotal=money(subtotal);this.taxTotal=money(taxTotal);this.grandTotal=this.subtotal.add(this.taxTotal);}
    public void submit(UUID actor,Instant at){require(PurchaseOrderStatus.DRAFT);if(grandTotal.signum()<0)throw new IllegalStateException("invalid total");status=PurchaseOrderStatus.SUBMITTED;submittedBy=actor;submittedAt=at;}
    public void approve(UUID actor,Instant at){require(PurchaseOrderStatus.SUBMITTED);status=PurchaseOrderStatus.APPROVED;approvedBy=actor;approvedAt=at;}
    public void cancel(UUID actor,Instant at,String reason){if(status==PurchaseOrderStatus.RECEIVED||status==PurchaseOrderStatus.PARTIALLY_RECEIVED||status==PurchaseOrderStatus.CANCELED)throw new IllegalStateException("purchase order cannot be canceled");status=PurchaseOrderStatus.CANCELED;canceledBy=actor;canceledAt=at;cancellationReason=Supplier.text(reason,"reason");}
    public void updateReceiptState(boolean complete){if(status!=PurchaseOrderStatus.APPROVED&&status!=PurchaseOrderStatus.PARTIALLY_RECEIVED)throw new IllegalStateException("purchase order is not receivable");status=complete?PurchaseOrderStatus.RECEIVED:PurchaseOrderStatus.PARTIALLY_RECEIVED;}
    private void require(PurchaseOrderStatus expected){if(status!=expected)throw new IllegalStateException("purchase order must be "+expected);}
    public static BigDecimal money(BigDecimal value){if(value==null||value.signum()<0)throw new IllegalArgumentException("money value is invalid");return value.setScale(2,RoundingMode.HALF_UP);}
    public UUID getLegalEntityId(){return legalEntityId;} public UUID getSupplierId(){return supplierId;} public String getOrderNumber(){return orderNumber;} public PurchaseOrderStatus getStatus(){return status;} public String getCurrency(){return currency;} public BigDecimal getSubtotal(){return subtotal;} public BigDecimal getTaxTotal(){return taxTotal;} public BigDecimal getGrandTotal(){return grandTotal;} public LocalDate getOrderDate(){return orderDate;} public LocalDate getExpectedDate(){return expectedDate;} public String getNotes(){return notes;} public UUID getSubmittedBy(){return submittedBy;} public Instant getSubmittedAt(){return submittedAt;} public UUID getApprovedBy(){return approvedBy;} public Instant getApprovedAt(){return approvedAt;} public UUID getCanceledBy(){return canceledBy;} public Instant getCanceledAt(){return canceledAt;} public String getCancellationReason(){return cancellationReason;}
}
