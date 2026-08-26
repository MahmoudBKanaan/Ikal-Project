package com.ikal.ops.waste.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.inventory.domain.InventoryItem;
import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name="waste_events")
public class WasteEvent extends IkalScopedEntity {
    @Column(name="storage_location_id",nullable=false) private UUID locationId;
    @Column(name="inventory_item_id",nullable=false) private UUID itemId;
    @Column(name="inventory_lot_id") private UUID lotId;
    @Column(name="quantity",nullable=false,precision=19,scale=4) private BigDecimal quantity;
    @Column(name="reason_code",nullable=false,length=100) private String reasonCode;
    @Column(name="reason_notes",length=2000) private String reasonNotes;
    @Column(name="unit_cost",nullable=false,precision=19,scale=4) private BigDecimal unitCost;
    @Column(name="total_cost",nullable=false,precision=19,scale=2) private BigDecimal totalCost;
    @Column(name="currency",nullable=false,length=3) private String currency;
    @Column(name="evidence_file_id") private UUID evidenceFileId;
    @Column(name="occurred_at",nullable=false) private Instant occurredAt;
    @Enumerated(EnumType.STRING) @Column(name="status",nullable=false,length=20) private WasteEventStatus status;
    @Column(name="approved_by") private UUID approvedBy; @Column(name="approved_at") private Instant approvedAt;
    @Column(name="rejected_by") private UUID rejectedBy; @Column(name="rejected_at") private Instant rejectedAt; @Column(name="rejection_reason",length=1000) private String rejectionReason;
    @Column(name="stock_movement_id") private UUID stockMovementId;
    protected WasteEvent() {}
    public WasteEvent(UUID companyId,UUID locationId,UUID itemId,UUID lotId,BigDecimal quantity,String reasonCode,String reasonNotes,BigDecimal unitCost,String currency,UUID evidenceFileId,Instant occurredAt){super(companyId);this.status=WasteEventStatus.DRAFT;updateDraft(locationId,itemId,lotId,quantity,reasonCode,reasonNotes,unitCost,currency,evidenceFileId,occurredAt);}
    public void updateDraft(UUID locationId,UUID itemId,UUID lotId,BigDecimal quantity,String reasonCode,String reasonNotes,BigDecimal unitCost,String currency,UUID evidenceFileId,Instant occurredAt){if(status!=WasteEventStatus.DRAFT)throw new IllegalStateException("only draft waste events can be updated");this.locationId=Objects.requireNonNull(locationId);this.itemId=Objects.requireNonNull(itemId);this.lotId=lotId;this.quantity=InventoryItem.quantity(quantity,false,"quantity");this.reasonCode=code(reasonCode);this.reasonNotes=optional(reasonNotes);this.unitCost=cost(unitCost);this.totalCost=this.quantity.multiply(this.unitCost).setScale(2,RoundingMode.HALF_UP);this.currency=Objects.requireNonNull(currency,"currency is required").trim().toUpperCase(Locale.ROOT);if(!this.currency.matches("[A-Z]{3}"))throw new IllegalArgumentException("currency is invalid");this.evidenceFileId=evidenceFileId;this.occurredAt=Objects.requireNonNull(occurredAt);}
    public void approve(UUID actor,Instant at,UUID movementId){if(status!=WasteEventStatus.DRAFT)throw new IllegalStateException("waste event must be draft");status=WasteEventStatus.APPROVED;approvedBy=Objects.requireNonNull(actor);approvedAt=Objects.requireNonNull(at);stockMovementId=Objects.requireNonNull(movementId);}
    public void reject(UUID actor,Instant at,String reason){if(status!=WasteEventStatus.DRAFT)throw new IllegalStateException("waste event must be draft");status=WasteEventStatus.REJECTED;rejectedBy=Objects.requireNonNull(actor);rejectedAt=Objects.requireNonNull(at);rejectionReason=text(reason,"reason");}
    private static BigDecimal cost(BigDecimal value){if(value==null||value.signum()<0||value.scale()>4)throw new IllegalArgumentException("unitCost is invalid");return value.setScale(4,RoundingMode.UNNECESSARY);} private static String text(String value,String field){if(value==null||value.isBlank())throw new IllegalArgumentException(field+" is required");return value.trim();} private static String code(String value){String normalized=text(value,"reasonCode").toUpperCase(Locale.ROOT);if(!normalized.matches("[A-Z0-9][A-Z0-9._-]{0,99}"))throw new IllegalArgumentException("reasonCode is invalid");return normalized;} private static String optional(String value){return value==null||value.isBlank()?null:value.trim();}
    public UUID getLocationId(){return locationId;} public UUID getItemId(){return itemId;} public UUID getLotId(){return lotId;} public BigDecimal getQuantity(){return quantity;} public String getReasonCode(){return reasonCode;} public String getReasonNotes(){return reasonNotes;} public BigDecimal getUnitCost(){return unitCost;} public BigDecimal getTotalCost(){return totalCost;} public String getCurrency(){return currency;} public UUID getEvidenceFileId(){return evidenceFileId;} public Instant getOccurredAt(){return occurredAt;} public WasteEventStatus getStatus(){return status;} public UUID getApprovedBy(){return approvedBy;} public Instant getApprovedAt(){return approvedAt;} public UUID getRejectedBy(){return rejectedBy;} public Instant getRejectedAt(){return rejectedAt;} public String getRejectionReason(){return rejectionReason;} public UUID getStockMovementId(){return stockMovementId;}
}
