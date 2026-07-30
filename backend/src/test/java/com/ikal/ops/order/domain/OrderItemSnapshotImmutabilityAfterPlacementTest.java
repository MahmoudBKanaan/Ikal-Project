package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.Modifier;
import jakarta.persistence.Column;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Contract tests for SKB immutable order-line snapshots after order placement. */
@Tag("unit")
class OrderItemSnapshotImmutabilityAfterPlacementTest {

    @Test
    void laterCatalogChangesAndOrderLifecycleDoNotAlterPlacedItemSnapshots() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID menuItemId = UUID.randomUUID();
        MenuItem catalogItem = new MenuItem(
                companyId,
                brandId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Chicken Burger",
                "برجر دجاج",
                "Original description",
                "الوصف الأصلي",
                null,
                12,
                null);
        OrderItem snapshot = new OrderItem(
                UUID.randomUUID(),
                menuItemId,
                catalogItem.getProductId(),
                catalogItem.getDisplayNameEn(),
                catalogItem.getDisplayNameAr(),
                2,
                new BigDecimal("25.0000"));
        Order order = order(companyId, brandId);

        order.place(Instant.parse("2026-07-15T10:00:00Z"));
        catalogItem.updateDisplay(
                "Renamed Burger", "برجر باسم جديد", "Changed", "وصف متغير", null);
        snapshot.confirm();
        snapshot.markPreparing();
        snapshot.markReady();
        snapshot.complete();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PLACED);
        assertThat(snapshot.getItemNameSnapshotEn()).isEqualTo("Chicken Burger");
        assertThat(snapshot.getItemNameSnapshotAr()).isEqualTo("برجر دجاج");
        assertThat(snapshot.getQuantity()).isEqualTo(2);
        assertThat(snapshot.getUnitPrice()).isEqualByComparingTo("25.0000");
        assertThat(snapshot.getTotalPrice()).isEqualByComparingTo("50.0000");
        assertThat(snapshot.getStatus()).isEqualTo(OrderItemStatus.COMPLETED);
    }

    @Test
    void laterModifierChangesCannotAlterPlacedModifierSnapshot() {
        Modifier catalogModifier = new Modifier(
                UUID.randomUUID(), "Extra cheese", "جبنة إضافية", new BigDecimal("2.5000"));
        OrderItemModifier snapshot = new OrderItemModifier(
                UUID.randomUUID(),
                UUID.randomUUID(),
                catalogModifier.getNameEn(),
                catalogModifier.getNameAr(),
                catalogModifier.getPriceDelta());

        catalogModifier.rename("Double cheese", "جبنة مضاعفة");
        catalogModifier.changePriceDelta(new BigDecimal("5.0000"));

        assertThat(snapshot.getModifierNameSnapshotEn()).isEqualTo("Extra cheese");
        assertThat(snapshot.getModifierNameSnapshotAr()).isEqualTo("جبنة إضافية");
        assertThat(snapshot.getPriceDeltaSnapshot()).isEqualByComparingTo("2.5000");
    }

    @Test
    void snapshotFieldsAreNonUpdatableAndExposeNoMutationMethods() throws Exception {
        for (String field : new String[] {
                "orderId", "menuItemId", "productId", "itemNameSnapshotEn",
                "itemNameSnapshotAr", "quantity", "unitPrice", "totalPrice"
        }) {
            assertThat(OrderItem.class.getDeclaredField(field).getAnnotation(Column.class).updatable())
                    .as("OrderItem.%s must be immutable after insert", field)
                    .isFalse();
        }
        for (String field : new String[] {
                "orderItemId", "modifierId", "modifierNameSnapshotEn",
                "modifierNameSnapshotAr", "priceDeltaSnapshot"
        }) {
            assertThat(OrderItemModifier.class.getDeclaredField(field).getAnnotation(Column.class).updatable())
                    .as("OrderItemModifier.%s must be immutable after insert", field)
                    .isFalse();
        }

        assertThat(Arrays.stream(OrderItem.class.getDeclaredMethods())
                        .map(method -> method.getName().toLowerCase())
                        .filter(name -> name.contains("snapshot") || name.contains("price")
                                || name.contains("quantity"))
                        .filter(name -> name.startsWith("set") || name.startsWith("change")
                                || name.startsWith("update") || name.startsWith("reprice")))
                .isEmpty();
        assertThat(Arrays.stream(OrderItemModifier.class.getDeclaredMethods())
                        .map(method -> method.getName().toLowerCase())
                        .filter(name -> name.startsWith("set") || name.startsWith("change")
                                || name.startsWith("update") || name.startsWith("reprice")))
                .isEmpty();
    }

    private static Order order(UUID companyId, UUID brandId) {
        return new Order(
                companyId,
                null,
                brandId,
                UUID.randomUUID(),
                null,
                UUID.randomUUID(),
                UUID.randomUUID(),
                OrderType.PICKUP,
                new BigDecimal("50.0000"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("50.0000"),
                "SAR",
                null);
    }
}
