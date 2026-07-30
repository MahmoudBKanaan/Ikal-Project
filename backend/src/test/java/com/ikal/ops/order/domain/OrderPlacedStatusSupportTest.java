package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OrderPlacedStatusSupportTest {
    private static final Instant PLACED_AT = Instant.parse("2026-07-14T10:00:00Z");

    @Test
    void draftEntersPlacedWithTheRequiredExactTimestamp() {
        Order order = draftOrder(null);

        order.place(PLACED_AT);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PLACED);
        assertThat(order.getPlacedAt()).isEqualTo(PLACED_AT);
    }

    @Test
    void placedOrderCanBeAcceptedWithoutChangingPlacementTimestamp() {
        Order order = placedOrder(UUID.randomUUID());

        order.accept();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
        assertThat(order.getPlacedAt()).isEqualTo(PLACED_AT);
    }

    @Test
    void placedOrderCanAssignKitchenBeforeAcceptance() {
        Order order = placedOrder(null);
        UUID kitchenId = UUID.randomUUID();

        order.assignKitchen(kitchenId);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PLACED);
        assertThat(order.getKitchenId()).isEqualTo(kitchenId);
    }

    @Test
    void placedOrderCanBeCancelledAndRetainsItsPlacementTimestamp() {
        Order order = placedOrder(null);

        order.cancel();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getPlacedAt()).isEqualTo(PLACED_AT);
    }

    @Test
    void placedOrderRejectsRepricingReplacementPlacementAndLaterTransitions() {
        Order order = placedOrder(UUID.randomUUID());

        assertThatThrownBy(() -> order.reprice(BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be DRAFT but was PLACED");
        assertThatThrownBy(() -> order.place(Instant.parse("2026-07-14T11:00:00Z")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be DRAFT but was PLACED");
        assertThatThrownBy(order::sendToKitchen)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be ACCEPTED but was PLACED");
        assertThatThrownBy(order::markPreparing)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be SENT_TO_KITCHEN but was PLACED");
        assertThatThrownBy(order::complete)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot complete from PLACED");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PLACED);
        assertThat(order.getPlacedAt()).isEqualTo(PLACED_AT);
    }

    @Test
    void databaseRequiresPlacedOrdersToHaveAPlacementTimestamp() throws Exception {
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("status IN('DRAFT','PLACED','ACCEPTED'");
        assertThat(migration).contains("status<>'DRAFT' AND placed_at IS NOT NULL");
    }

    private static Order placedOrder(UUID kitchenId) {
        Order order = draftOrder(kitchenId);
        order.place(PLACED_AT);
        return order;
    }

    private static Order draftOrder(UUID kitchenId) {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                kitchenId, null, UUID.randomUUID(), OrderType.PICKUP,
                new BigDecimal("100.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("15.0000"), new BigDecimal("115.0000"), "SAR", null);
    }
}
