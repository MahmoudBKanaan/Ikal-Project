package com.ikal.ops.inventory.service;

import static com.ikal.ops.inventory.dto.InventoryDtos.*;

import com.ikal.ops.audit.*;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.inventory.domain.*;
import com.ikal.ops.inventory.repository.*;
import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.repository.KitchenRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.product.domain.*;
import com.ikal.ops.product.repository.*;
import com.ikal.ops.security.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class InventoryService {
  private static final String READ = "inventory.read";
  private static final String MANAGE = "inventory.manage";
  private final InventoryItemRepository items;
  private final StorageLocationRepository locations;
  private final InventoryLotRepository lots;
  private final StockMovementRepository movements;
  private final StockCountRepository counts;
  private final StockCountLineRepository countLines;
  private final InventoryCommandReceiptRepository receipts;
  private final ProductVariantRepository variants;
  private final ProductRepository products;
  private final OutletRepository outlets;
  private final KitchenRepository kitchens;
  private final PermissionService permissions;
  private final AuditService audit;
  private final Clock clock;

  public InventoryService(
      InventoryItemRepository items,
      StorageLocationRepository locations,
      InventoryLotRepository lots,
      StockMovementRepository movements,
      StockCountRepository counts,
      StockCountLineRepository countLines,
      InventoryCommandReceiptRepository receipts,
      ProductVariantRepository variants,
      ProductRepository products,
      OutletRepository outlets,
      KitchenRepository kitchens,
      PermissionService permissions,
      AuditService audit,
      Clock clock) {
    this.items = items;
    this.locations = locations;
    this.lots = lots;
    this.movements = movements;
    this.counts = counts;
    this.countLines = countLines;
    this.receipts = receipts;
    this.variants = variants;
    this.products = products;
    this.outlets = outlets;
    this.kitchens = kitchens;
    this.permissions = permissions;
    this.audit = audit;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<InventoryItemResponse> searchItems(CurrentUser user) {
    requireAnyScope(user, READ);
    return items
        .findAllByIkalCompanyIdAndDeletedAtIsNullOrderByNameEn(user.ikalCompanyId())
        .stream()
        .map(item -> itemResponse(item, user))
        .toList();
  }

  @Transactional(readOnly = true)
  public InventoryItemResponse getItem(UUID id, CurrentUser user) {
    requireAnyScope(user, READ);
    return itemResponse(item(id, user), user);
  }

  @Transactional
  public InventoryItemResponse createItem(
      InventoryItemRequest request, String key, CurrentUser user) {
    requireAnyScope(user, MANAGE);
    String fingerprint = fp("item-create", request);
    UUID replay = replay(user, key, "item-create", fingerprint);
    if (replay != null) return itemResponse(item(replay, user), user);
    validateVariant(request.productVariantId(), user);
    if (items.existsByIkalCompanyIdAndCodeAndDeletedAtIsNull(
        user.ikalCompanyId(), InventoryItem.code(request.code())))
      throw new IllegalStateException("inventory item code already exists");
    if (items.existsByIkalCompanyIdAndProductVariantIdAndDeletedAtIsNull(
        user.ikalCompanyId(), request.productVariantId()))
      throw new IllegalStateException("product variant already has an inventory item");
    InventoryItem value =
        new InventoryItem(
            user.ikalCompanyId(),
            request.productVariantId(),
            request.code(),
            request.nameEn(),
            request.nameAr(),
            request.baseUnit(),
            request.reorderLevel());
    if (request.status() == InventoryStatus.INACTIVE)
      value.update(
          request.code(),
          request.nameEn(),
          request.nameAr(),
          request.baseUnit(),
          request.reorderLevel(),
          InventoryStatus.INACTIVE);
    value.markCreated(user.userId());
    items.save(value);
    record(user, "inventory.item.created", "INVENTORY_ITEM", value.getId());
    receipt(user, key, "item-create", fingerprint, value.getId());
    return itemResponse(value, user);
  }

  @Transactional
  public InventoryItemResponse updateItem(
      UUID id, InventoryItemRequest request, String key, CurrentUser user) {
    requireAnyScope(user, MANAGE);
    String fingerprint = fp("item-update:" + id, request);
    UUID replay = replay(user, key, "item-update", fingerprint);
    InventoryItem value = item(replay == null ? id : replay, user);
    if (replay != null) return itemResponse(value, user);
    if (!value.getProductVariantId().equals(request.productVariantId()))
      throw new IllegalArgumentException("productVariantId is immutable");
    String code = InventoryItem.code(request.code());
    if (!value.getCode().equals(code)
        && items.existsByIkalCompanyIdAndCodeAndDeletedAtIsNull(user.ikalCompanyId(), code))
      throw new IllegalStateException("inventory item code already exists");
    value.update(
        code,
        request.nameEn(),
        request.nameAr(),
        request.baseUnit(),
        request.reorderLevel(),
        request.status() == null ? value.getStatus() : request.status());
    value.markUpdated(user.userId());
    items.save(value);
    record(user, "inventory.item.updated", "INVENTORY_ITEM", id);
    receipt(user, key, "item-update", fingerprint, id);
    return itemResponse(value, user);
  }

  @Transactional(readOnly = true)
  public List<StorageLocationResponse> searchLocations(CurrentUser user) {
    return locations
        .findAllByIkalCompanyIdAndDeletedAtIsNullOrderByNameEn(user.ikalCompanyId())
        .stream()
        .filter(location -> canAccess(location, user, READ))
        .map(StorageLocationResponse::from)
        .toList();
  }

  @Transactional
  public StorageLocationResponse createLocation(
      StorageLocationRequest request, String key, CurrentUser user) {
    authorizeOwner(request.outletId(), request.kitchenId(), user);
    String fingerprint = fp("location-create", request);
    UUID replay = replay(user, key, "location-create", fingerprint);
    if (replay != null) return StorageLocationResponse.from(location(replay, user));
    String code = InventoryItem.code(request.code());
    if (locations.existsByIkalCompanyIdAndCodeAndDeletedAtIsNull(user.ikalCompanyId(), code))
      throw new IllegalStateException("storage location code already exists");
    validateOwner(request.outletId(), request.kitchenId(), user);
    StorageLocation value =
        new StorageLocation(
            user.ikalCompanyId(),
            request.outletId(),
            request.kitchenId(),
            code,
            request.nameEn(),
            request.nameAr(),
            request.locationType());
    if (request.status() == InventoryStatus.INACTIVE)
      value.update(
          request.outletId(),
          request.kitchenId(),
          code,
          request.nameEn(),
          request.nameAr(),
          request.locationType(),
          InventoryStatus.INACTIVE);
    value.markCreated(user.userId());
    locations.save(value);
    record(user, "inventory.location.created", "STORAGE_LOCATION", value.getId());
    receipt(user, key, "location-create", fingerprint, value.getId());
    return StorageLocationResponse.from(value);
  }

  @Transactional
  public StorageLocationResponse updateLocation(
      UUID id, StorageLocationRequest request, String key, CurrentUser user) {
    String fingerprint = fp("location-update:" + id, request);
    UUID replay = replay(user, key, "location-update", fingerprint);
    StorageLocation value = location(replay == null ? id : replay, user);
    authorize(value, user);
    if (replay != null) return StorageLocationResponse.from(value);
    if (!Objects.equals(value.getOutletId(), request.outletId())
        || !Objects.equals(value.getKitchenId(), request.kitchenId()))
      throw new IllegalArgumentException("storage location ownership is immutable");
    String code = InventoryItem.code(request.code());
    if (!value.getCode().equals(code)
        && locations.existsByIkalCompanyIdAndCodeAndDeletedAtIsNull(user.ikalCompanyId(), code))
      throw new IllegalStateException("storage location code already exists");
    value.update(
        request.outletId(),
        request.kitchenId(),
        code,
        request.nameEn(),
        request.nameAr(),
        request.locationType(),
        request.status() == null ? value.getStatus() : request.status());
    value.markUpdated(user.userId());
    locations.save(value);
    record(user, "inventory.location.updated", "STORAGE_LOCATION", id);
    receipt(user, key, "location-update", fingerprint, id);
    return StorageLocationResponse.from(value);
  }

  @Transactional(readOnly = true)
  public List<InventoryLotResponse> searchLots(UUID itemId, CurrentUser user) {
    requireAnyScope(user, READ);
    if (itemId != null) item(itemId, user);
    List<InventoryLot> candidates =
        itemId == null
            ? lots.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByExpiryDateAsc(
                user.ikalCompanyId())
            : lots.findAllByIkalCompanyIdAndInventoryItemIdAndDeletedAtIsNullOrderByExpiryDateAsc(
                user.ikalCompanyId(), itemId);
    if (hasCompanyPermission(user, READ)) {
      return candidates.stream().map(InventoryLotResponse::from).toList();
    }
    Set<UUID> accessibleLotIds =
        movements.search(user.ikalCompanyId(), itemId, null, null).stream()
            .filter(movement -> canAccess(location(movement.getLocationId(), user), user, READ))
            .map(StockMovement::getLotId)
            .filter(Objects::nonNull)
            .collect(java.util.stream.Collectors.toSet());
    return candidates.stream()
        .filter(lot -> accessibleLotIds.contains(lot.getId()))
        .map(InventoryLotResponse::from)
        .toList();
  }

  @Transactional
  public InventoryLotResponse createLot(InventoryLotRequest request, String key, CurrentUser user) {
    permissions.require(user, MANAGE, RequiredScope.ikalCompany(user.ikalCompanyId()));
    InventoryItem item = item(request.itemId(), user);
    String fingerprint = fp("lot-create", request);
    UUID replay = replay(user, key, "lot-create", fingerprint);
    if (replay != null) return InventoryLotResponse.from(lot(replay, item.getId(), user));
    String lotNumber = InventoryItem.text(request.lotNumber(), "lotNumber");
    if (lots.findByIkalCompanyIdAndInventoryItemIdAndLotNumberAndDeletedAtIsNull(
            user.ikalCompanyId(), item.getId(), lotNumber)
        .isPresent()) {
      throw new IllegalStateException("inventory lot number already exists for item");
    }
    InventoryLot value =
        new InventoryLot(
            user.ikalCompanyId(),
            item.getId(),
            lotNumber,
            request.expiryDate(),
            request.supplierId());
    if (request.status() != null && request.status() != InventoryLotStatus.ACTIVE) {
      value.update(request.expiryDate(), request.supplierId(), request.status());
    }
    value.markCreated(user.userId());
    lots.save(value);
    record(user, "inventory.lot.created", "INVENTORY_LOT", value.getId());
    receipt(user, key, "lot-create", fingerprint, value.getId());
    return InventoryLotResponse.from(value);
  }

  @Transactional
  public InventoryLotResponse updateLot(
      UUID id, InventoryLotRequest request, String key, CurrentUser user) {
    permissions.require(user, MANAGE, RequiredScope.ikalCompany(user.ikalCompanyId()));
    String fingerprint = fp("lot-update:" + id, request);
    UUID replay = replay(user, key, "lot-update", fingerprint);
    InventoryLot value =
        lots.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                replay == null ? id : replay, user.ikalCompanyId())
            .orElseThrow(() -> missing("inventory_lot"));
    if (replay != null) return InventoryLotResponse.from(value);
    if (!value.getInventoryItemId().equals(request.itemId())) {
      throw new IllegalArgumentException("itemId is immutable");
    }
    if (!value.getLotNumber().equals(InventoryItem.text(request.lotNumber(), "lotNumber"))) {
      throw new IllegalArgumentException("lotNumber is immutable");
    }
    value.update(
        request.expiryDate(),
        request.supplierId(),
        request.status() == null ? value.getStatus() : request.status());
    value.markUpdated(user.userId());
    lots.save(value);
    record(user, "inventory.lot.updated", "INVENTORY_LOT", value.getId());
    receipt(user, key, "lot-update", fingerprint, value.getId());
    return InventoryLotResponse.from(value);
  }

  @Transactional(readOnly = true)
  public List<InventoryBalanceResponse> balances(UUID locationId, UUID itemId, CurrentUser user) {
    if (locationId != null) authorizeRead(location(locationId, user), user);
    else requireAnyScope(user, READ);
    if (itemId != null) item(itemId, user);
    return movements.balances(user.ikalCompanyId(), locationId, itemId).stream()
        .filter(balance -> canAccess(location(balance.getLocationId(), user), user, READ))
        .map(InventoryBalanceResponse::from)
        .toList();
  }

  @Transactional(readOnly = true)
  public List<StockMovementResponse> searchMovements(
      UUID itemId, UUID locationId, UUID lotId, CurrentUser user) {
    if (locationId != null) authorizeRead(location(locationId, user), user);
    else requireAnyScope(user, READ);
    return movements.search(user.ikalCompanyId(), itemId, locationId, lotId).stream()
        .filter(movement -> canAccess(location(movement.getLocationId(), user), user, READ))
        .map(StockMovementResponse::from)
        .toList();
  }

  @Transactional(isolation = Isolation.SERIALIZABLE)
  public StockMovementResponse adjust(AdjustmentRequest request, String key, CurrentUser user) {
    StorageLocation location = location(request.locationId(), user);
    authorize(location, user);
    InventoryItem item = item(request.itemId(), user);
    String fingerprint = fp("adjust", request);
    UUID replay = replay(user, key, "adjust", fingerprint);
    if (replay != null) return StockMovementResponse.from(movement(replay, user));
    if (request.quantityDelta().signum() == 0)
      throw new IllegalArgumentException("quantityDelta cannot be zero");
    InventoryLot lot = resolveLot(request, item, key, user);
    BigDecimal current =
        balance(user, item.getId(), location.getId(), lot == null ? null : lot.getId());
    if (current.add(request.quantityDelta()).signum() < 0)
      throw new IllegalStateException("adjustment would make stock negative");
    StockMovement value =
        new StockMovement(
            user.ikalCompanyId(),
            item.getId(),
            location.getId(),
            lot == null ? null : lot.getId(),
            StockMovementType.ADJUSTMENT,
            request.quantityDelta(),
            "MANUAL_ADJUSTMENT",
            null,
            null,
            request.reason(),
            clock.instant(),
            user.userId(),
            safeKey(key));
    movements.save(value);
    record(user, "inventory.stock.adjusted", "STOCK_MOVEMENT", value.getId());
    receipt(user, key, "adjust", fingerprint, value.getId());
    return StockMovementResponse.from(value);
  }

  @Transactional(isolation = Isolation.SERIALIZABLE)
  public TransferResponse transfer(TransferRequest request, String key, CurrentUser user) {
    if (request.fromLocationId().equals(request.toLocationId()))
      throw new IllegalArgumentException("transfer locations must differ");
    StorageLocation from = location(request.fromLocationId(), user),
        to = location(request.toLocationId(), user);
    authorize(from, user);
    authorize(to, user);
    InventoryItem item = item(request.itemId(), user);
    InventoryLot lot = request.lotId() == null ? null : lot(request.lotId(), item.getId(), user);
    String fingerprint = fp("transfer", request);
    UUID replay = replay(user, key, "transfer", fingerprint);
    if (replay != null) return transferResponse(replay, user);
    BigDecimal quantity = InventoryItem.quantity(request.quantity(), false, "quantity");
    if (balance(user, item.getId(), from.getId(), lot == null ? null : lot.getId())
            .compareTo(quantity)
        < 0) throw new IllegalStateException("insufficient stock for transfer");
    UUID transferId = UUID.randomUUID();
    Instant at = clock.instant();
    String commandKey = safeKey(key);
    StockMovement outbound =
        new StockMovement(
            user.ikalCompanyId(),
            item.getId(),
            from.getId(),
            lot == null ? null : lot.getId(),
            StockMovementType.TRANSFER_OUT,
            quantity.negate(),
            "TRANSFER",
            transferId,
            transferId,
            request.reason(),
            at,
            user.userId(),
            commandKey);
    StockMovement inbound =
        new StockMovement(
            user.ikalCompanyId(),
            item.getId(),
            to.getId(),
            lot == null ? null : lot.getId(),
            StockMovementType.TRANSFER_IN,
            quantity,
            "TRANSFER",
            transferId,
            transferId,
            request.reason(),
            at,
            user.userId(),
            commandKey);
    movements.saveAll(List.of(outbound, inbound));
    record(user, "inventory.stock.transferred", "STOCK_TRANSFER", transferId);
    receipt(user, key, "transfer", fingerprint, transferId);
    return new TransferResponse(
        transferId, StockMovementResponse.from(outbound), StockMovementResponse.from(inbound));
  }

  @Transactional(readOnly = true)
  public List<StockCountResponse> searchCounts(CurrentUser user) {
    return counts
        .findAllByIkalCompanyIdAndDeletedAtIsNullOrderByStartedAtDesc(user.ikalCompanyId())
        .stream()
        .filter(count -> canAccess(location(count.getLocationId(), user), user, READ))
        .map(count -> countResponse(count, user))
        .toList();
  }

  @Transactional
  public StockCountResponse startCount(
      StartStockCountRequest request, String key, CurrentUser user) {
    StorageLocation location = location(request.locationId(), user);
    authorize(location, user);
    String fingerprint = fp("count-start", request);
    UUID replay = replay(user, key, "count-start", fingerprint);
    if (replay != null) return countResponse(count(replay, user), user);
    StockCount value =
        new StockCount(user.ikalCompanyId(), location.getId(), user.userId(), clock.instant());
    value.markCreated(user.userId());
    counts.save(value);
    record(user, "inventory.count.started", "STOCK_COUNT", value.getId());
    receipt(user, key, "count-start", fingerprint, value.getId());
    return countResponse(value, user);
  }

  @Transactional(isolation = Isolation.SERIALIZABLE)
  public StockCountResponse recordCountLine(
      UUID countId, StockCountLineRequest request, String key, CurrentUser user) {
    StockCount count = count(countId, user);
    authorize(location(count.getLocationId(), user), user);
    if (count.getStatus() != StockCountStatus.OPEN)
      throw new IllegalStateException("stock count is not open");
    InventoryItem item = item(request.itemId(), user);
    if (request.lotId() != null) lot(request.lotId(), item.getId(), user);
    String fingerprint = fp("count-line:" + countId, request);
    UUID replay = replay(user, key, "count-line", fingerprint);
    if (replay != null) return countResponse(count, user);
    BigDecimal expected = balance(user, item.getId(), count.getLocationId(), request.lotId());
    StockCountLine line =
        countLines
            .findLine(user.ikalCompanyId(), countId, item.getId(), request.lotId())
            .orElseGet(
                () -> {
                  StockCountLine created =
                      new StockCountLine(
                          user.ikalCompanyId(),
                          countId,
                          item.getId(),
                          request.lotId(),
                          expected,
                          request.countedQuantity());
                  created.markCreated(user.userId());
                  return created;
                });
    if (line.getId() != null) {
      line.recount(request.countedQuantity());
      line.markUpdated(user.userId());
    }
    countLines.save(line);
    record(user, "inventory.count.line_recorded", "STOCK_COUNT", countId);
    receipt(user, key, "count-line", fingerprint, countId);
    return countResponse(count, user);
  }

  @Transactional(isolation = Isolation.SERIALIZABLE)
  public StockCountResponse completeCount(UUID id, String key, CurrentUser user) {
    StockCount count = count(id, user);
    authorize(location(count.getLocationId(), user), user);
    String fingerprint = fp("count-complete:" + id, id);
    UUID replay = replay(user, key, "count-complete", fingerprint);
    if (replay != null) return countResponse(count, user);
    List<StockCountLine> lines =
        countLines.findAllByStockCountIdAndIkalCompanyIdAndDeletedAtIsNullOrderByItemId(
            id, user.ikalCompanyId());
    if (lines.isEmpty()) throw new IllegalStateException("stock count requires at least one line");
    BigDecimal total = BigDecimal.ZERO.setScale(4);
    Instant at = clock.instant();
    for (StockCountLine line : lines) {
      BigDecimal current = balance(user, line.getItemId(), count.getLocationId(), line.getLotId());
      BigDecimal delta = line.getCountedQuantity().subtract(current);
      total = total.add(delta.abs());
      if (delta.signum() != 0)
        movements.save(
            new StockMovement(
                user.ikalCompanyId(),
                line.getItemId(),
                count.getLocationId(),
                line.getLotId(),
                StockMovementType.COUNT_RECONCILIATION,
                delta,
                "STOCK_COUNT",
                id,
                null,
                "Stock count reconciliation",
                at,
                user.userId(),
                "count:" + id + ":" + line.getId()));
    }
    count.complete(user.userId(), at, total);
    count.markUpdated(user.userId());
    counts.save(count);
    record(user, "inventory.count.completed", "STOCK_COUNT", id);
    receipt(user, key, "count-complete", fingerprint, id);
    return countResponse(count, user);
  }

  private InventoryItemResponse itemResponse(InventoryItem item, CurrentUser user) {
    return InventoryItemResponse.from(
        item,
        lots.findAllByIkalCompanyIdAndInventoryItemIdAndDeletedAtIsNullOrderByExpiryDateAsc(
            user.ikalCompanyId(), item.getId()));
  }

  private StockCountResponse countResponse(StockCount count, CurrentUser user) {
    return StockCountResponse.from(
        count,
        countLines.findAllByStockCountIdAndIkalCompanyIdAndDeletedAtIsNullOrderByItemId(
            count.getId(), user.ikalCompanyId()));
  }

  private InventoryItem item(UUID id, CurrentUser user) {
    return items
        .findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
        .orElseThrow(() -> missing("inventory_item"));
  }

  private StorageLocation location(UUID id, CurrentUser user) {
    return locations
        .findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
        .orElseThrow(() -> missing("storage_location"));
  }

  private StockCount count(UUID id, CurrentUser user) {
    return counts
        .findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
        .orElseThrow(() -> missing("stock_count"));
  }

  private StockMovement movement(UUID id, CurrentUser user) {
    StockMovement value = movements.findById(id).orElseThrow(() -> missing("stock_movement"));
    if (!value.getCompanyId().equals(user.ikalCompanyId())) throw missing("stock_movement");
    return value;
  }

  private InventoryLot lot(UUID id, UUID itemId, CurrentUser user) {
    InventoryLot value =
        lots.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
            .orElseThrow(() -> missing("inventory_lot"));
    if (!value.getInventoryItemId().equals(itemId))
      throw new IllegalArgumentException("lot does not belong to inventory item");
    return value;
  }

  private InventoryLot resolveLot(
      AdjustmentRequest request, InventoryItem item, String key, CurrentUser user) {
    if (request.lotId() != null && request.lotNumber() != null)
      throw new IllegalArgumentException("provide lotId or lotNumber, not both");
    if (request.lotId() != null) return lot(request.lotId(), item.getId(), user);
    if (request.lotNumber() == null) return null;
    return lots.findByIkalCompanyIdAndInventoryItemIdAndLotNumberAndDeletedAtIsNull(
            user.ikalCompanyId(), item.getId(), request.lotNumber().trim())
        .orElseGet(
            () -> {
              if (request.quantityDelta().signum() < 0)
                throw new IllegalStateException("cannot create a lot with negative stock");
              InventoryLot value =
                  new InventoryLot(
                      user.ikalCompanyId(),
                      item.getId(),
                      request.lotNumber(),
                      request.lotExpiry(),
                      request.supplierId());
              value.markCreated(user.userId());
              return lots.save(value);
            });
  }

  private BigDecimal balance(CurrentUser user, UUID itemId, UUID locationId, UUID lotId) {
    BigDecimal value = movements.balance(user.ikalCompanyId(), itemId, locationId, lotId);
    return value == null ? BigDecimal.ZERO.setScale(4) : value.setScale(4);
  }

  private TransferResponse transferResponse(UUID transferId, CurrentUser user) {
    List<StockMovement> legs =
        movements.search(user.ikalCompanyId(), null, null, null).stream()
            .filter(m -> transferId.equals(m.getTransferId()))
            .toList();
    if (legs.size() != 2) throw missing("stock_transfer");
    StockMovement
        out =
            legs.stream()
                .filter(m -> m.getType() == StockMovementType.TRANSFER_OUT)
                .findFirst()
                .orElseThrow(),
        in =
            legs.stream()
                .filter(m -> m.getType() == StockMovementType.TRANSFER_IN)
                .findFirst()
                .orElseThrow();
    return new TransferResponse(
        transferId, StockMovementResponse.from(out), StockMovementResponse.from(in));
  }

  private void validateVariant(UUID variantId, CurrentUser user) {
    ProductVariant variant =
        variants.findAccessibleById(variantId).orElseThrow(() -> missing("product_variant"));
    Product product =
        products.findAccessibleById(variant.getProductId()).orElseThrow(() -> missing("product"));
    if (!product.belongsToIkalCompany(user.ikalCompanyId())) throw missing("product_variant");
  }

  private void validateOwner(UUID outletId, UUID kitchenId, CurrentUser user) {
    if ((outletId == null) == (kitchenId == null))
      throw new IllegalArgumentException("exactly one location owner is required");
    if (outletId != null) {
      Outlet outlet = outlets.findAccessibleById(outletId).orElseThrow(() -> missing("outlet"));
      if (!outlet.belongsToIkalCompany(user.ikalCompanyId())) throw missing("outlet");
    } else {
      Kitchen kitchen =
          kitchens.findAccessibleById(kitchenId).orElseThrow(() -> missing("kitchen"));
      if (!kitchen.belongsToIkalCompany(user.ikalCompanyId())) throw missing("kitchen");
    }
  }

  private boolean canAccess(StorageLocation location, CurrentUser user, String permission) {
    if (location.getOutletId() != null
        && permissions.hasPermission(
            user, permission, RequiredScope.outlet(location.getOutletId()))) return true;
    if (location.getKitchenId() != null
        && permissions.hasPermission(
            user, permission, RequiredScope.kitchen(location.getKitchenId()))) return true;
    return permissions.hasPermission(
        user, permission, RequiredScope.ikalCompany(user.ikalCompanyId()));
  }

  private void authorize(StorageLocation location, CurrentUser user) {
    if (!canAccess(location, user, MANAGE))
      throw new org.springframework.security.access.AccessDeniedException(
          "inventory location scope required");
  }

  private void authorizeRead(StorageLocation location, CurrentUser user) {
    if (!canAccess(location, user, READ))
      throw new org.springframework.security.access.AccessDeniedException(
          "inventory location scope required");
  }

  private void authorizeOwner(UUID outletId, UUID kitchenId, CurrentUser user) {
    if (outletId != null && permissions.hasPermission(user, MANAGE, RequiredScope.outlet(outletId)))
      return;
    if (kitchenId != null
        && permissions.hasPermission(user, MANAGE, RequiredScope.kitchen(kitchenId))) return;
    permissions.require(user, MANAGE, RequiredScope.ikalCompany(user.ikalCompanyId()));
  }

  private void requireAnyScope(CurrentUser user, String permission) {
    if (permissions.hasPermission(
        user, permission, RequiredScope.ikalCompany(user.ikalCompanyId()))) return;
    for (UUID id : user.allowedOutletIds())
      if (permissions.hasPermission(user, permission, RequiredScope.outlet(id))) return;
    for (UUID id : user.allowedKitchenIds())
      if (permissions.hasPermission(user, permission, RequiredScope.kitchen(id))) return;
    permissions.require(user, permission, RequiredScope.ikalCompany(user.ikalCompanyId()));
  }

  private boolean hasCompanyPermission(CurrentUser user, String permission) {
    return permissions.hasPermission(
        user, permission, RequiredScope.ikalCompany(user.ikalCompanyId()));
  }

  private void record(CurrentUser user, String action, String type, UUID id) {
    audit.record(AuditCommand.of(user.ikalCompanyId(), null, user.userId(), action, type, id));
  }

  private UUID replay(CurrentUser user, String key, String operation, String fingerprint) {
    String safe = safeKey(key);
    return receipts
        .find(user.ikalCompanyId(), safe)
        .map(
            receipt -> {
              if (!receipt.getOperation().equals(operation)
                  || !receipt.getFingerprint().equals(fingerprint))
                throw new IllegalStateException(
                    "Idempotency-Key was reused with a different inventory command");
              return receipt.getResourceId();
            })
        .orElse(null);
  }

  private void receipt(
      CurrentUser user, String key, String operation, String fingerprint, UUID id) {
    receipts.save(
        new InventoryCommandReceipt(
            user.ikalCompanyId(), safeKey(key), operation, fingerprint, id, clock.instant()));
  }

  private static String safeKey(String key) {
    if (key == null || !key.trim().matches("[A-Za-z0-9._:-]{8,128}"))
      throw new IllegalArgumentException(
          "Idempotency-Key is required and must be 8-128 safe characters");
    return key.trim();
  }

  private static String fp(String operation, Object command) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(
                      (operation + "|" + Objects.toString(command, ""))
                          .getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException error) {
      throw new IllegalStateException(error);
    }
  }

  private static NotFoundOrAccessDeniedException missing(String resource) {
    return NotFoundOrAccessDeniedException.forResource(resource);
  }
}
