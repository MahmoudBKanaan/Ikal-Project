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
class OrderOutForDeliveryStatusSupportTest {
    private static final Instant PLACED_AT = Instant.parse("2026-07-14T10:00:00Z");

    @Test
    void deliveryTypesEnterOutForDeliveryOnlyFromReady() {
        for (OrderType type : new OrderType[]{OrderType.DELIVERY, OrderType.PLATFORM_DELIVERY}) {
            Order order = readyOrder(type);

            order.markOutForDelivery();

            assertThat(order.getStatus()).as(type.name())
                    .isEqualTo(OrderStatus.OUT_FOR_DELIVERY);
            assertThat(order.getPlacedAt()).isEqualTo(PLACED_AT);
        }
    }

    @Test
    void outForDeliveryOrderCanComplete() {
        Order order = outForDeliveryOrder(OrderType.DELIVERY);

        order.complete();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void nonDeliveryTypesCannotEnterOutForDelivery() {
        for (OrderType type : new OrderType[]{
                OrderType.PICKUP, OrderType.DINE_IN, OrderType.DRIVE_THROUGH}) {
            Order order = readyOrder(type);

            assertThatThrownBy(order::markOutForDelivery)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("order type does not support delivery dispatch");
            assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);
        }
    }

    @Test
    void outForDeliveryOrderRejectsCancellationKitchenChangeAndPrematureRefund() {
        Order order = outForDeliveryOrder(OrderType.PLATFORM_DELIVERY);
        UUID originalKitchen = order.getKitchenId();

        assertThatThrownBy(order::cancel)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot cancel from OUT_FOR_DELIVERY");
        assertThatThrownBy(() -> order.assignKitchen(UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("kitchen cannot be assigned from OUT_FOR_DELIVERY");
        assertThatThrownBy(order::requestRefund)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be COMPLETED but was OUT_FOR_DELIVERY");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.OUT_FOR_DELIVERY);
        assertThat(order.getKitchenId()).isEqualTo(originalKitchen);
    }

    @Test
    void outForDeliveryOrderRejectsDuplicateAndBackwardTransitions() {
        Order order = outForDeliveryOrder(OrderType.DELIVERY);

        assertThatThrownBy(order::markOutForDelivery)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be READY but was OUT_FOR_DELIVERY");
        assertThatThrownBy(order::markReady)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be PREPARING but was OUT_FOR_DELIVERY");
        assertThatThrownBy(order::markPreparing)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be SENT_TO_KITCHEN but was OUT_FOR_DELIVERY");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.OUT_FOR_DELIVERY);
    }

    @Test
    void databaseStatusConstraintIncludesOutForDelivery() throws Exception {
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("'READY','OUT_FOR_DELIVERY','COMPLETED'");
        assertThat(migration).contains("status<>'DRAFT' AND placed_at IS NOT NULL");
    }

    private static Order outForDeliveryOrder(OrderType type) {
        Order order = readyOrder(type);
        order.markOutForDelivery();
        return order;
    }

    private static Order readyOrder(OrderType type) {
        boolean delivery = type == OrderType.DELIVERY || type == OrderType.PLATFORM_DELIVERY;
        BigDecimal deliveryFee = delivery ? new BigDecimal("12.0000") : BigDecimal.ZERO;
        BigDecimal grandTotal = new BigDecimal("115.0000").add(deliveryFee);
        Order order = new Order(UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), null, UUID.randomUUID(), type,
                new BigDecimal("100.0000"), BigDecimal.ZERO, deliveryFee,
                new BigDecimal("15.0000"), grandTotal, "SAR", null);
        order.place(PLACED_AT);
        order.accept();
        order.sendToKitchen();
        order.markPreparing();
        order.markReady();
        return order;
    }
}
