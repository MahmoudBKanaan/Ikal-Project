package com.ikal.ops.purchasing.dto;

import com.ikal.ops.purchasing.domain.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public final class PurchasingDtos {
    private PurchasingDtos() {}

    public record PurchasingItemOptionResponse(UUID id,String code,String nameEn,String nameAr,String baseUnit){public static PurchasingItemOptionResponse from(com.ikal.ops.inventory.domain.InventoryItem v){return new PurchasingItemOptionResponse(v.getId(),v.getCode(),v.getNameEn(),v.getNameAr(),v.getBaseUnit());}}
    public record InventoryDestinationResponse(UUID id,String code,String nameEn,String nameAr,String locationType,UUID outletId,UUID kitchenId){public static InventoryDestinationResponse from(com.ikal.ops.inventory.domain.StorageLocation v){return new InventoryDestinationResponse(v.getId(),v.getCode(),v.getNameEn(),v.getNameAr(),v.getLocationType().name(),v.getOutletId(),v.getKitchenId());}}

    public record SupplierRequest(@NotNull UUID legalEntityId,@NotBlank @Size(max=100) String code,@NotBlank @Size(max=255) String nameEn,@NotBlank @Size(max=255) String nameAr,@Size(max=255) String contactName,@Email @Size(max=255) String contactEmail,@Size(max=50) String contactPhone,@Size(max=80) String taxReference,SupplierStatus status) {}
    public record SupplierResponse(UUID id,UUID legalEntityId,String code,String nameEn,String nameAr,String contactName,String contactEmail,String contactPhone,String taxReference,SupplierStatus status){public static SupplierResponse from(Supplier v){return new SupplierResponse(v.getId(),v.getLegalEntityId(),v.getCode(),v.getNameEn(),v.getNameAr(),v.getContactName(),v.getContactEmail(),v.getContactPhone(),v.getTaxReference(),v.getStatus());}}

    public record PurchaseOrderLineRequest(@NotNull UUID inventoryItemId,@NotNull @DecimalMin(value="0",inclusive=false) @Digits(integer=15,fraction=4) BigDecimal quantity,@NotNull @DecimalMin("0") @Digits(integer=15,fraction=4) BigDecimal unitPrice,@NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer=3,fraction=4) BigDecimal taxRate) {}
    public record PurchaseOrderRequest(@NotNull UUID legalEntityId,@NotNull UUID supplierId,@NotBlank @Size(max=100) String orderNumber,@NotBlank @Pattern(regexp="[A-Za-z]{3}") String currency,@NotNull LocalDate orderDate,LocalDate expectedDate,@Size(max=2000) String notes,@NotEmpty List<@Valid PurchaseOrderLineRequest> lines) {}
    public record PurchaseOrderLineResponse(UUID id,int lineNumber,UUID inventoryItemId,BigDecimal quantity,BigDecimal receivedQuantity,BigDecimal unitPrice,BigDecimal taxRate,BigDecimal subtotal,BigDecimal taxAmount,BigDecimal total){public static PurchaseOrderLineResponse from(PurchaseOrderLine v){return new PurchaseOrderLineResponse(v.getId(),v.getLineNumber(),v.getInventoryItemId(),v.getQuantity(),v.getReceivedQuantity(),v.getUnitPrice(),v.getTaxRate(),v.getSubtotal(),v.getTaxAmount(),v.getTotal());}}
    public record PurchaseOrderResponse(UUID id,UUID legalEntityId,UUID supplierId,String orderNumber,PurchaseOrderStatus status,String currency,BigDecimal subtotal,BigDecimal taxTotal,BigDecimal grandTotal,LocalDate orderDate,LocalDate expectedDate,String notes,UUID submittedBy,Instant submittedAt,UUID approvedBy,Instant approvedAt,UUID canceledBy,Instant canceledAt,String cancellationReason,List<PurchaseOrderLineResponse> lines){public static PurchaseOrderResponse from(PurchaseOrder v,List<PurchaseOrderLine> lines){return new PurchaseOrderResponse(v.getId(),v.getLegalEntityId(),v.getSupplierId(),v.getOrderNumber(),v.getStatus(),v.getCurrency(),v.getSubtotal(),v.getTaxTotal(),v.getGrandTotal(),v.getOrderDate(),v.getExpectedDate(),v.getNotes(),v.getSubmittedBy(),v.getSubmittedAt(),v.getApprovedBy(),v.getApprovedAt(),v.getCanceledBy(),v.getCanceledAt(),v.getCancellationReason(),lines.stream().map(PurchaseOrderLineResponse::from).toList());}}
    public record CancelPurchaseOrderRequest(@NotBlank @Size(max=1000) String reason) {}

    public record GoodsReceiptLineRequest(@NotNull UUID purchaseOrderLineId,@NotNull @DecimalMin(value="0",inclusive=false) @Digits(integer=15,fraction=4) BigDecimal quantity,UUID lotId,@Size(max=120) String lotNumber,LocalDate lotExpiry) {}
    public record GoodsReceiptRequest(@NotNull UUID locationId,@NotBlank @Size(max=100) String receiptNumber,@Size(max=255) String supplierDeliveryReference,@NotEmpty List<@Valid GoodsReceiptLineRequest> lines) {}
    public record GoodsReceiptLineResponse(UUID id,UUID purchaseOrderLineId,UUID inventoryItemId,UUID inventoryLotId,BigDecimal quantity){public static GoodsReceiptLineResponse from(GoodsReceiptLine v){return new GoodsReceiptLineResponse(v.getId(),v.getPurchaseOrderLineId(),v.getInventoryItemId(),v.getInventoryLotId(),v.getQuantity());}}
    public record GoodsReceiptResponse(UUID id,UUID purchaseOrderId,UUID locationId,String receiptNumber,GoodsReceiptStatus status,String supplierDeliveryReference,Instant receivedAt,UUID receivedBy,BigDecimal totalQuantity,List<GoodsReceiptLineResponse> lines){public static GoodsReceiptResponse from(GoodsReceipt v,List<GoodsReceiptLine> lines){return new GoodsReceiptResponse(v.getId(),v.getPurchaseOrderId(),v.getLocationId(),v.getReceiptNumber(),v.getStatus(),v.getSupplierDeliveryReference(),v.getReceivedAt(),v.getReceivedBy(),v.getTotalQuantity(),lines.stream().map(GoodsReceiptLineResponse::from).toList());}}
}
