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
class OrderAcceptedStatusSupportTest {
    private static final Instant PLACED_AT = Instant.parse("2026-07-14T10:00:00Z");

    @Test
    void placedOrderEntersAcceptedAndRetainsPlacementTimestamp() {
        Order order = placedOrder(UUID.randomUUID());

        order.accept();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
        assertThat(order.getPlacedAt()).isEqualTo(PLACED_AT);
    }

    @Test
    void acceptedOrderCanAssignKitchenAndSendToKitchen() {
        Order order = acceptedOrder(null);
        UUID kitchenId = UUID.randomUUID();

        order.assignKitchen(kitchenId);
        order.sendToKitchen();

        assertThat(order.getKitchenId()).isEqualTo(kitchenId);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SENT_TO_KITCHEN);
    }

    @Test
    void acceptedOrderWithoutKitchenCannotBeSentAndStateIsPreserved() {
        Order order = acceptedOrder(null);

        assertThatThrownBy(order::sendToKitchen)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("kitchenId is required");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
        assertThat(order.getKitchenId()).isNull();
    }

    @Test
    void acceptedOrderCanStillBeCancelled() {
        Order order = acceptedOrder(UUID.randomUUID());

        order.cancel();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getPlacedAt()).isEqualTo(PLACED_AT);
    }

    @Test
    void acceptedOrderRejectsDuplicateAcceptanceRepricingAndLifecycleShortcuts() {
        Order order = acceptedOrder(UUID.randomUUID());

        assertThatThrownBy(order::accept)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be PLACED but was ACCEPTED");
        assertThatThrownBy(() -> order.reprice(BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be DRAFT but was ACCEPTED");
        assertThatThrownBy(order::markPreparing)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be SENT_TO_KITCHEN but was ACCEPTED");
        assertThatThrownBy(order::markReady)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be PREPARING but was ACCEPTED");
        assertThatThrownBy(order::complete)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot complete from ACCEPTED");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
    }

    @Test
    void databaseStatusConstraintIncludesAccepted() throws Exception {
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("'PLACED','ACCEPTED','SENT_TO_KITCHEN'");
        assertThat(migration).contains("status<>'DRAFT' AND placed_at IS NOT NULL");
    }

    private static Order acceptedOrder(UUID kitchenId) {
        Order order = placedOrder(kitchenId);
        order.accept();
        return order;
    }

    private static Order placedOrder(UUID kitchenId) {
        Order order = new Order(UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                kitchenId, null, UUID.randomUUID(), OrderType.PICKUP,
                new BigDecimal("100.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("15.0000"), new BigDecimal("115.0000"), "SAR", null);
        order.place(PLACED_AT);
        return order;
    }
}
