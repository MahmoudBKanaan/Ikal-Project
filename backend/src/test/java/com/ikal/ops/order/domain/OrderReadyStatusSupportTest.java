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
class OrderReadyStatusSupportTest {
    private static final Instant PLACED_AT = Instant.parse("2026-07-14T10:00:00Z");

    @Test
    void preparingOrderEntersReadyAndRetainsFulfillmentContext() {
        Order order = preparingOrder(OrderType.PICKUP);
        UUID kitchenId = order.getKitchenId();

        order.markReady();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);
        assertThat(order.getKitchenId()).isEqualTo(kitchenId);
        assertThat(order.getPlacedAt()).isEqualTo(PLACED_AT);
    }

    @Test
    void nonDeliveryReadyOrdersCompleteDirectly() {
        for (OrderType type : new OrderType[]{
                OrderType.PICKUP, OrderType.DINE_IN, OrderType.DRIVE_THROUGH}) {
            Order order = readyOrder(type);

            order.complete();

            assertThat(order.getStatus()).as(type.name()).isEqualTo(OrderStatus.COMPLETED);
        }
    }

    @Test
    void deliveryReadyOrdersMustDispatchBeforeCompletion() {
        for (OrderType type : new OrderType[]{OrderType.DELIVERY, OrderType.PLATFORM_DELIVERY}) {
            Order order = readyOrder(type);

            assertThatThrownBy(order::complete)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("delivery order must be out for delivery");
            assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);

            order.markOutForDelivery();
            assertThat(order.getStatus()).isEqualTo(OrderStatus.OUT_FOR_DELIVERY);
        }
    }

    @Test
    void readyOrderRejectsCancellationKitchenChangeAndDuplicateReadyTransition() {
        Order order = readyOrder(OrderType.PICKUP);
        UUID originalKitchen = order.getKitchenId();

        assertThatThrownBy(order::cancel)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot cancel from READY");
        assertThatThrownBy(() -> order.assignKitchen(UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("kitchen cannot be assigned from READY");
        assertThatThrownBy(order::markReady)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be PREPARING but was READY");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);
        assertThat(order.getKitchenId()).isEqualTo(originalKitchen);
    }

    @Test
    void nonDeliveryReadyOrderRejectsDeliveryDispatchWithoutChangingState() {
        Order order = readyOrder(OrderType.DINE_IN);

        assertThatThrownBy(order::markOutForDelivery)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order type does not support delivery dispatch");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);
    }

    @Test
    void databaseStatusConstraintIncludesReadyAndItsTwoValidExitStatuses() throws Exception {
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("'PREPARING','READY','OUT_FOR_DELIVERY','COMPLETED'");
        assertThat(migration).contains("status<>'DRAFT' AND placed_at IS NOT NULL");
    }

    private static Order readyOrder(OrderType type) {
        Order order = preparingOrder(type);
        order.markReady();
        return order;
    }

    private static Order preparingOrder(OrderType type) {
        BigDecimal deliveryFee = type == OrderType.DELIVERY
                || type == OrderType.PLATFORM_DELIVERY
                ? new BigDecimal("12.0000") : BigDecimal.ZERO;
        BigDecimal grandTotal = new BigDecimal("115.0000").add(deliveryFee);
        Order order = new Order(UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), null, UUID.randomUUID(), type,
                new BigDecimal("100.0000"), BigDecimal.ZERO, deliveryFee,
                new BigDecimal("15.0000"), grandTotal, "SAR", null);
        order.place(PLACED_AT);
        order.accept();
        order.sendToKitchen();
        order.markPreparing();
        return order;
    }
}
