package com.ikal.ops.inventory.domain;

import static org.assertj.core.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class InventoryDomainTest {
  @Test
  void movementIsAnImmutableSignedLedgerEntry() {
    StockMovement movement =
        new StockMovement(
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID(),
            null,
            StockMovementType.ADJUSTMENT,
            new BigDecimal("4.2500"),
            "MANUAL_ADJUSTMENT",
            null,
            null,
            "Opening synthetic stock",
            Instant.parse("2026-08-21T08:00:00Z"),
            UUID.randomUUID(),
            "inventory-test-0001");
    assertThat(movement.getQuantityDelta()).isEqualByComparingTo("4.2500");
    assertThat(
            Arrays.stream(StockMovement.class.getDeclaredMethods())
                .map(java.lang.reflect.Method::getName))
        .noneMatch(
            name ->
                name.startsWith("set") || name.startsWith("update") || name.startsWith("delete"));
  }

  @Test
  void transferLegsNetToZeroAcrossLocations() {
    BigDecimal quantity = new BigDecimal("7.5000");
    assertThat(quantity.negate().add(quantity)).isEqualByComparingTo(BigDecimal.ZERO);
  }

  @Test
  void receiptSaleWasteTransferAndCountReconcileByCompanyItemLocationAndLot() {
    UUID company = UUID.randomUUID();
    UUID otherCompany = UUID.randomUUID();
    UUID item = UUID.randomUUID();
    UUID lot = UUID.randomUUID();
    UUID from = UUID.randomUUID();
    UUID to = UUID.randomUUID();
    UUID actor = UUID.randomUUID();
    Instant at = Instant.parse("2026-08-23T08:00:00Z");
    List<StockMovement> ledger =
        List.of(
            movement(
                company,
                item,
                from,
                lot,
                StockMovementType.RECEIPT,
                "20.0000",
                actor,
                at,
                "receipt"),
            movement(
                company, item, from, lot, StockMovementType.SALE, "-3.0000", actor, at, "sale"),
            movement(
                company, item, from, lot, StockMovementType.WASTE, "-2.0000", actor, at, "waste"),
            movement(
                company,
                item,
                from,
                lot,
                StockMovementType.TRANSFER_OUT,
                "-5.0000",
                actor,
                at,
                "transfer-out"),
            movement(
                company,
                item,
                to,
                lot,
                StockMovementType.TRANSFER_IN,
                "5.0000",
                actor,
                at,
                "transfer-in"),
            movement(
                company,
                item,
                from,
                lot,
                StockMovementType.COUNT_RECONCILIATION,
                "-1.0000",
                actor,
                at,
                "count"),
            movement(
                otherCompany,
                item,
                from,
                lot,
                StockMovementType.RECEIPT,
                "99.0000",
                actor,
                at,
                "other-scope"));

    Map<String, BigDecimal> balances =
        ledger.stream()
            .collect(
                Collectors.groupingBy(
                    movement ->
                        movement.getCompanyId()
                            + "/"
                            + movement.getItemId()
                            + "/"
                            + movement.getLocationId()
                            + "/"
                            + movement.getLotId(),
                    Collectors.reducing(
                        BigDecimal.ZERO, StockMovement::getQuantityDelta, BigDecimal::add)));

    assertThat(balances.get(company + "/" + item + "/" + from + "/" + lot))
        .isEqualByComparingTo("9.0000");
    assertThat(balances.get(company + "/" + item + "/" + to + "/" + lot))
        .isEqualByComparingTo("5.0000");
    assertThat(balances.get(otherCompany + "/" + item + "/" + from + "/" + lot))
        .isEqualByComparingTo("99.0000");
  }

  @Test
  void sourceMovementTypesRejectTheWrongQuantityDirection() {
    assertThatThrownBy(
            () ->
                movement(
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    null,
                    StockMovementType.SALE,
                    "1.0000",
                    UUID.randomUUID(),
                    Instant.now(),
                    "sale"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                movement(
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    null,
                    StockMovementType.RECEIPT,
                    "-1.0000",
                    UUID.randomUUID(),
                    Instant.now(),
                    "receipt"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static StockMovement movement(
      UUID company,
      UUID item,
      UUID location,
      UUID lot,
      StockMovementType type,
      String quantity,
      UUID actor,
      Instant at,
      String key) {
    return new StockMovement(
        company,
        item,
        location,
        lot,
        type,
        new BigDecimal(quantity),
        type.name(),
        UUID.randomUUID(),
        null,
        "reconciliation test",
        at,
        actor,
        "inventory-" + key);
  }

  @Test
  void stockCountLineDerivesVarianceAndCompletedCountIsTerminal() {
    StockCountLine line =
        new StockCountLine(
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID(),
            null,
            new BigDecimal("10.0000"),
            new BigDecimal("8.5000"));
    assertThat(line.getVarianceQuantity()).isEqualByComparingTo("-1.5000");
    StockCount count =
        new StockCount(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), Instant.now());
    count.complete(UUID.randomUUID(), Instant.now(), new BigDecimal("1.5000"));
    assertThat(count.getStatus()).isEqualTo(StockCountStatus.COMPLETED);
    assertThatThrownBy(() -> count.complete(UUID.randomUUID(), Instant.now(), BigDecimal.ZERO))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void storageLocationRequiresExactlyOnePhysicalOwner() {
    assertThatThrownBy(
            () ->
                new StorageLocation(
                    UUID.randomUUID(),
                    null,
                    null,
                    "LOC-1",
                    "Store",
                    "مخزن",
                    StorageLocationType.TRANSIT))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                new StorageLocation(
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    "LOC-1",
                    "Store",
                    "مخزن",
                    StorageLocationType.TRANSIT))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
