package com.ikal.ops.waste.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.ikal.ops.audit.*;
import com.ikal.ops.file.domain.*;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.inventory.domain.*;
import com.ikal.ops.inventory.repository.*;
import com.ikal.ops.security.*;
import com.ikal.ops.waste.domain.*;
import com.ikal.ops.waste.dto.WasteDtos.*;
import com.ikal.ops.waste.repository.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

class WasteServiceTest {
  private final UUID companyId = UUID.randomUUID();
  private final UUID actorId = UUID.randomUUID();
  private final UUID outletId = UUID.randomUUID();
  private final UUID eventId = UUID.randomUUID();
  private final UUID locationId = UUID.randomUUID();
  private final UUID itemId = UUID.randomUUID();
  private final UUID lotId = UUID.randomUUID();
  private final CurrentUser user = new CurrentUser(actorId, companyId, "reviewer", Set.of("waste.manage"), Set.of());
  private final WasteEventRepository events = mock(WasteEventRepository.class);
  private final WasteCommandReceiptRepository receipts = mock(WasteCommandReceiptRepository.class);
  private final InventoryItemRepository items = mock(InventoryItemRepository.class);
  private final StorageLocationRepository locations = mock(StorageLocationRepository.class);
  private final InventoryLotRepository lots = mock(InventoryLotRepository.class);
  private final StockMovementRepository movements = mock(StockMovementRepository.class);
  private final FileAssetRepository files = mock(FileAssetRepository.class);
  private final PermissionService permissions = mock(PermissionService.class);
  private final AuditService audit = mock(AuditService.class);
  private final Clock clock = Clock.fixed(Instant.parse("2026-08-21T11:00:00Z"), ZoneOffset.UTC);
  private final WasteService service = new WasteService(events, receipts, items, locations, lots, movements, files, permissions, audit, clock);
  private WasteEvent event;

  @BeforeEach
  void setUp() {
    event = new WasteEvent(companyId, locationId, itemId, lotId, new BigDecimal("2.0000"), "SPOILAGE", "damaged package", new BigDecimal("4.5000"), "SAR", null, Instant.parse("2026-08-21T10:00:00Z"));
    ReflectionTestUtils.setField(event, "id", eventId);
    InventoryItem item = new InventoryItem(companyId, UUID.randomUUID(), "ITEM-WASTE", "Waste item", "صنف هدر", "KG", BigDecimal.ZERO);
    ReflectionTestUtils.setField(item, "id", itemId);
    StorageLocation location = new StorageLocation(companyId, outletId, null, "STORE-WASTE", "Store", "مخزن", StorageLocationType.OUTLET_STORE);
    ReflectionTestUtils.setField(location, "id", locationId);
    InventoryLot lot = new InventoryLot(companyId, itemId, "LOT-2026-01", LocalDate.of(2026, 12, 31), null);
    ReflectionTestUtils.setField(lot, "id", lotId);
    when(events.findByIdAndIkalCompanyIdAndDeletedAtIsNull(eventId, companyId)).thenReturn(Optional.of(event));
    when(items.findByIdAndIkalCompanyIdAndDeletedAtIsNull(itemId, companyId)).thenReturn(Optional.of(item));
    when(locations.findByIdAndIkalCompanyIdAndDeletedAtIsNull(locationId, companyId)).thenReturn(Optional.of(location));
    when(lots.findByIdAndIkalCompanyIdAndDeletedAtIsNull(lotId, companyId)).thenReturn(Optional.of(lot));
    when(permissions.hasPermission(eq(user), eq("waste.manage"), any())).thenReturn(true);
  }

  @Test
  void approvalPostsAuditableNegativeMovementAgainstTheExactLotAndLocation() {
    UUID movementId = UUID.randomUUID();
    when(receipts.find(companyId, "waste-key-0001")).thenReturn(Optional.empty());
    when(movements.balance(companyId, itemId, locationId, lotId)).thenReturn(new BigDecimal("5.0000"));
    when(movements.save(any())).thenAnswer(invocation -> {
      StockMovement value = invocation.getArgument(0);
      ReflectionTestUtils.setField(value, "id", movementId);
      return value;
    });

    var response = service.approve(eventId, "waste-key-0001", user);

    assertThat(response.status()).isEqualTo(WasteEventStatus.APPROVED);
    assertThat(response.stockMovementId()).isEqualTo(movementId);
    assertThat(response.allowedActions()).isEmpty();
    ArgumentCaptor<StockMovement> movement = ArgumentCaptor.forClass(StockMovement.class);
    verify(movements).save(movement.capture());
    assertThat(movement.getValue().getType()).isEqualTo(StockMovementType.WASTE);
    assertThat(movement.getValue().getQuantityDelta()).isEqualByComparingTo("-2.0000");
    assertThat(movement.getValue().getLocationId()).isEqualTo(locationId);
    assertThat(movement.getValue().getLotId()).isEqualTo(lotId);
    assertThat(movement.getValue().getSourceId()).isEqualTo(eventId);
    verify(audit).record(argThat(command -> command.action().equals("waste.event.approved") && command.resourceId().equals(eventId)));
  }

  @Test
  void rejectionIsAuditedAndDoesNotChangeInventory() {
    when(receipts.find(companyId, "waste-key-0002")).thenReturn(Optional.empty());

    var response = service.reject(eventId, new RejectWasteEventRequest("Evidence did not support the quantity"), "waste-key-0002", user);

    assertThat(response.status()).isEqualTo(WasteEventStatus.REJECTED);
    assertThat(response.stockMovementId()).isNull();
    assertThat(response.allowedActions()).isEmpty();
    verify(movements, never()).save(any());
    verify(audit).record(argThat(command -> command.action().equals("waste.event.rejected") && command.resourceId().equals(eventId)));
  }

  @Test
  void createRejectsEvidenceThatHasNotReachedCleanAndActive() {
    UUID evidenceId = UUID.randomUUID();
    FileAsset evidence = mock(FileAsset.class);
    when(evidence.getPurpose()).thenReturn(FilePurpose.WASTE_EVIDENCE);
    when(evidence.hasPassedVirusScan()).thenReturn(false);
    when(files.findAccessibleByIdAndIkalCompanyId(evidenceId, companyId)).thenReturn(Optional.of(evidence));
    WasteEventRequest request = new WasteEventRequest(locationId, itemId, lotId, BigDecimal.ONE, "SPOILAGE", null, BigDecimal.ONE, "SAR", evidenceId, clock.instant());

    assertThatThrownBy(() -> service.create(request, "waste-key-0003", user))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("CLEAN and ACTIVE");
    verify(events, never()).save(any());
    verify(audit, never()).record(any(AuditCommand.class));
  }
}
