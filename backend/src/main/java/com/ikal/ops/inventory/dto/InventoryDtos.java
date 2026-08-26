package com.ikal.ops.inventory.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.inventory.domain.*;
import com.ikal.ops.inventory.repository.InventoryBalanceProjection;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public final class InventoryDtos {
  private InventoryDtos() {}

  public record InventoryItemRequest(
      @NotNull UUID productVariantId,
      @NotBlank String code,
      @NotBlank String nameEn,
      @NotBlank String nameAr,
      @NotBlank String baseUnit,
      @NotNull
          @DecimalMin("0.0000")
          @Digits(integer = 15, fraction = 4)
          @JsonFormat(shape = JsonFormat.Shape.STRING)
          BigDecimal reorderLevel,
      InventoryStatus status) {}

  public record InventoryItemResponse(
      UUID id,
      UUID productVariantId,
      String code,
      String nameEn,
      String nameAr,
      String baseUnit,
      @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal reorderLevel,
      InventoryStatus status,
      List<InventoryLotResponse> lots) {
    public static InventoryItemResponse from(InventoryItem item, List<InventoryLot> lots) {
      return new InventoryItemResponse(
          item.getId(),
          item.getProductVariantId(),
          item.getCode(),
          item.getNameEn(),
          item.getNameAr(),
          item.getBaseUnit(),
          item.getReorderLevel(),
          item.getStatus(),
          lots.stream().map(InventoryLotResponse::from).toList());
    }
  }

  public record InventoryLotResponse(
      UUID id,
      UUID itemId,
      String lotNumber,
      LocalDate expiryDate,
      UUID supplierId,
      InventoryLotStatus status) {
    public static InventoryLotResponse from(InventoryLot lot) {
      return new InventoryLotResponse(
          lot.getId(),
          lot.getInventoryItemId(),
          lot.getLotNumber(),
          lot.getExpiryDate(),
          lot.getSupplierId(),
          lot.getStatus());
    }
  }

  public record InventoryLotRequest(
      @NotNull UUID itemId,
      @NotBlank @Size(max = 120) String lotNumber,
      LocalDate expiryDate,
      UUID supplierId,
      InventoryLotStatus status) {}

  public record StorageLocationRequest(
      UUID outletId,
      UUID kitchenId,
      @NotBlank String code,
      @NotBlank String nameEn,
      @NotBlank String nameAr,
      @NotNull StorageLocationType locationType,
      InventoryStatus status) {}

  public record StorageLocationResponse(
      UUID id,
      UUID outletId,
      UUID kitchenId,
      String code,
      String nameEn,
      String nameAr,
      StorageLocationType locationType,
      InventoryStatus status) {
    public static StorageLocationResponse from(StorageLocation location) {
      return new StorageLocationResponse(
          location.getId(),
          location.getOutletId(),
          location.getKitchenId(),
          location.getCode(),
          location.getNameEn(),
          location.getNameAr(),
          location.getLocationType(),
          location.getStatus());
    }
  }

  public record AdjustmentRequest(
      @NotNull UUID itemId,
      @NotNull UUID locationId,
      UUID lotId,
      String lotNumber,
      LocalDate lotExpiry,
      UUID supplierId,
      @NotNull @Digits(integer = 15, fraction = 4) @JsonFormat(shape = JsonFormat.Shape.STRING)
          BigDecimal quantityDelta,
      @NotBlank @Size(max = 1000) String reason) {}

  public record TransferRequest(
      @NotNull UUID itemId,
      @NotNull UUID fromLocationId,
      @NotNull UUID toLocationId,
      UUID lotId,
      @NotNull
          @DecimalMin(value = "0.0001")
          @Digits(integer = 15, fraction = 4)
          @JsonFormat(shape = JsonFormat.Shape.STRING)
          BigDecimal quantity,
      @NotBlank @Size(max = 1000) String reason) {}

  public record StockMovementResponse(
      UUID id,
      UUID itemId,
      UUID locationId,
      UUID lotId,
      StockMovementType type,
      @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal quantityDelta,
      String sourceType,
      UUID sourceId,
      UUID transferId,
      String reason,
      @JsonFormat(shape = JsonFormat.Shape.STRING) Instant occurredAt,
      UUID actorUserId) {
    public static StockMovementResponse from(StockMovement movement) {
      return new StockMovementResponse(
          movement.getId(),
          movement.getItemId(),
          movement.getLocationId(),
          movement.getLotId(),
          movement.getType(),
          movement.getQuantityDelta(),
          movement.getSourceType(),
          movement.getSourceId(),
          movement.getTransferId(),
          movement.getReason(),
          movement.getOccurredAt(),
          movement.getActorUserId());
    }
  }

  public record TransferResponse(
      UUID transferId, StockMovementResponse outbound, StockMovementResponse inbound) {}

  public record InventoryBalanceResponse(
      UUID locationId,
      UUID itemId,
      UUID lotId,
      @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal quantity) {
    public static InventoryBalanceResponse from(InventoryBalanceProjection balance) {
      return new InventoryBalanceResponse(
          balance.getLocationId(), balance.getItemId(), balance.getLotId(), balance.getQuantity());
    }
  }

  public record StartStockCountRequest(@NotNull UUID locationId) {}

  public record StockCountLineRequest(
      @NotNull UUID itemId,
      UUID lotId,
      @NotNull
          @DecimalMin("0.0000")
          @Digits(integer = 15, fraction = 4)
          @JsonFormat(shape = JsonFormat.Shape.STRING)
          BigDecimal countedQuantity) {}

  public record StockCountLineResponse(
      UUID id,
      UUID itemId,
      UUID lotId,
      @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal expectedQuantity,
      @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal countedQuantity,
      @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal varianceQuantity) {
    static StockCountLineResponse from(StockCountLine line) {
      return new StockCountLineResponse(
          line.getId(),
          line.getItemId(),
          line.getLotId(),
          line.getExpectedQuantity(),
          line.getCountedQuantity(),
          line.getVarianceQuantity());
    }
  }

  public record StockCountResponse(
      UUID id,
      UUID locationId,
      StockCountStatus status,
      UUID startedBy,
      @JsonFormat(shape = JsonFormat.Shape.STRING) Instant startedAt,
      UUID completedBy,
      @JsonFormat(shape = JsonFormat.Shape.STRING) Instant completedAt,
      @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal varianceTotal,
      List<StockCountLineResponse> lines) {
    public static StockCountResponse from(StockCount count, List<StockCountLine> lines) {
      return new StockCountResponse(
          count.getId(),
          count.getLocationId(),
          count.getStatus(),
          count.getStartedBy(),
          count.getStartedAt(),
          count.getCompletedBy(),
          count.getCompletedAt(),
          count.getVarianceTotal(),
          lines.stream().map(StockCountLineResponse::from).toList());
    }
  }
}
