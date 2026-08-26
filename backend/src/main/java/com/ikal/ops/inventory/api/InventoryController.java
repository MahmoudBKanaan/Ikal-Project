package com.ikal.ops.inventory.api;

import static com.ikal.ops.inventory.dto.InventoryDtos.*;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.inventory.service.InventoryService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {
  private final InventoryService inventory;

  public InventoryController(InventoryService inventory) {
    this.inventory = inventory;
  }

  @GetMapping("/items")
  @PreAuthorize("hasAuthority('inventory.read')")
  @Operation(operationId = "searchInventoryItems")
  public ApiResponse<List<InventoryItemResponse>> searchInventoryItems(CurrentUser user) {
    return ApiResponse.success(inventory.searchItems(user));
  }

  @PostMapping("/items")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('inventory.manage')")
  @Operation(operationId = "createInventoryItem")
  public ApiResponse<InventoryItemResponse> createInventoryItem(
      @RequestHeader("Idempotency-Key") String key,
      @Valid @RequestBody InventoryItemRequest request,
      CurrentUser user) {
    return ApiResponse.success(inventory.createItem(request, key, user));
  }

  @GetMapping("/items/{id}")
  @PreAuthorize("hasAuthority('inventory.read')")
  @Operation(operationId = "getInventoryItem")
  public ApiResponse<InventoryItemResponse> getInventoryItem(
      @PathVariable UUID id, CurrentUser user) {
    return ApiResponse.success(inventory.getItem(id, user));
  }

  @PatchMapping("/items/{id}")
  @PreAuthorize("hasAuthority('inventory.manage')")
  @Operation(operationId = "updateInventoryItem")
  public ApiResponse<InventoryItemResponse> updateInventoryItem(
      @PathVariable UUID id,
      @RequestHeader("Idempotency-Key") String key,
      @Valid @RequestBody InventoryItemRequest request,
      CurrentUser user) {
    return ApiResponse.success(inventory.updateItem(id, request, key, user));
  }

  @GetMapping("/locations")
  @PreAuthorize("hasAuthority('inventory.read')")
  @Operation(operationId = "searchStorageLocations")
  public ApiResponse<List<StorageLocationResponse>> searchStorageLocations(CurrentUser user) {
    return ApiResponse.success(inventory.searchLocations(user));
  }

  @PostMapping("/locations")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('inventory.manage')")
  @Operation(operationId = "createStorageLocation")
  public ApiResponse<StorageLocationResponse> createStorageLocation(
      @RequestHeader("Idempotency-Key") String key,
      @Valid @RequestBody StorageLocationRequest request,
      CurrentUser user) {
    return ApiResponse.success(inventory.createLocation(request, key, user));
  }

  @PatchMapping("/locations/{id}")
  @PreAuthorize("hasAuthority('inventory.manage')")
  @Operation(operationId = "updateStorageLocation")
  public ApiResponse<StorageLocationResponse> updateStorageLocation(
      @PathVariable UUID id,
      @RequestHeader("Idempotency-Key") String key,
      @Valid @RequestBody StorageLocationRequest request,
      CurrentUser user) {
    return ApiResponse.success(inventory.updateLocation(id, request, key, user));
  }

  @GetMapping("/lots")
  @PreAuthorize("hasAuthority('inventory.read')")
  @Operation(operationId = "searchInventoryLots")
  public ApiResponse<List<InventoryLotResponse>> searchInventoryLots(
      @RequestParam(required = false) UUID itemId, CurrentUser user) {
    return ApiResponse.success(inventory.searchLots(itemId, user));
  }

  @PostMapping("/lots")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('inventory.manage')")
  @Operation(operationId = "createInventoryLot")
  public ApiResponse<InventoryLotResponse> createInventoryLot(
      @RequestHeader("Idempotency-Key") String key,
      @Valid @RequestBody InventoryLotRequest request,
      CurrentUser user) {
    return ApiResponse.success(inventory.createLot(request, key, user));
  }

  @PatchMapping("/lots/{id}")
  @PreAuthorize("hasAuthority('inventory.manage')")
  @Operation(operationId = "updateInventoryLot")
  public ApiResponse<InventoryLotResponse> updateInventoryLot(
      @PathVariable UUID id,
      @RequestHeader("Idempotency-Key") String key,
      @Valid @RequestBody InventoryLotRequest request,
      CurrentUser user) {
    return ApiResponse.success(inventory.updateLot(id, request, key, user));
  }

  @GetMapping("/balances")
  @PreAuthorize("hasAuthority('inventory.read')")
  @Operation(operationId = "getInventoryBalances")
  public ApiResponse<List<InventoryBalanceResponse>> getInventoryBalances(
      @RequestParam(required = false) UUID locationId,
      @RequestParam(required = false) UUID itemId,
      CurrentUser user) {
    return ApiResponse.success(inventory.balances(locationId, itemId, user));
  }

  @GetMapping("/movements")
  @PreAuthorize("hasAuthority('inventory.read')")
  @Operation(operationId = "searchStockMovements")
  public ApiResponse<List<StockMovementResponse>> searchStockMovements(
      @RequestParam(required = false) UUID itemId,
      @RequestParam(required = false) UUID locationId,
      @RequestParam(required = false) UUID lotId,
      CurrentUser user) {
    return ApiResponse.success(inventory.searchMovements(itemId, locationId, lotId, user));
  }

  @PostMapping("/movements/adjustments")
  @PreAuthorize("hasAuthority('inventory.manage')")
  @Operation(operationId = "createStockAdjustment")
  public ApiResponse<StockMovementResponse> createStockAdjustment(
      @RequestHeader("Idempotency-Key") String key,
      @Valid @RequestBody AdjustmentRequest request,
      CurrentUser user) {
    return ApiResponse.success(inventory.adjust(request, key, user));
  }

  @PostMapping("/movements/transfers")
  @PreAuthorize("hasAuthority('inventory.manage')")
  @Operation(operationId = "transferStock")
  public ApiResponse<TransferResponse> transferStock(
      @RequestHeader("Idempotency-Key") String key,
      @Valid @RequestBody TransferRequest request,
      CurrentUser user) {
    return ApiResponse.success(inventory.transfer(request, key, user));
  }

  @GetMapping("/counts")
  @PreAuthorize("hasAuthority('inventory.read')")
  @Operation(operationId = "searchStockCounts")
  public ApiResponse<List<StockCountResponse>> searchStockCounts(CurrentUser user) {
    return ApiResponse.success(inventory.searchCounts(user));
  }

  @PostMapping("/counts")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('inventory.manage')")
  @Operation(operationId = "startStockCount")
  public ApiResponse<StockCountResponse> startStockCount(
      @RequestHeader("Idempotency-Key") String key,
      @Valid @RequestBody StartStockCountRequest request,
      CurrentUser user) {
    return ApiResponse.success(inventory.startCount(request, key, user));
  }

  @PostMapping("/counts/{id}/lines")
  @PreAuthorize("hasAuthority('inventory.manage')")
  @Operation(operationId = "recordStockCountLine")
  public ApiResponse<StockCountResponse> recordStockCountLine(
      @PathVariable UUID id,
      @RequestHeader("Idempotency-Key") String key,
      @Valid @RequestBody StockCountLineRequest request,
      CurrentUser user) {
    return ApiResponse.success(inventory.recordCountLine(id, request, key, user));
  }

  @PostMapping("/counts/{id}/complete")
  @PreAuthorize("hasAuthority('inventory.manage')")
  @Operation(operationId = "completeStockCount")
  public ApiResponse<StockCountResponse> completeStockCount(
      @PathVariable UUID id, @RequestHeader("Idempotency-Key") String key, CurrentUser user) {
    return ApiResponse.success(inventory.completeCount(id, key, user));
  }
}
