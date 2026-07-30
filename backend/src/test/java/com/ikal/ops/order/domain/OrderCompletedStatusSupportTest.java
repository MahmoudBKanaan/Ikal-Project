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
class OrderCompletedStatusSupportTest {
    private static final Instant PLACED_AT = Instant.parse("2026-07-14T10:00:00Z");

    @Test
    void nonDeliveryOrdersCompleteDirectlyFromReady() {
        for (OrderType type : new OrderType[]{
                OrderType.PICKUP, OrderType.DINE_IN, OrderType.DRIVE_THROUGH}) {
            Order order = readyOrder(type);

            order.complete();

            assertThat(order.getStatus()).as(type.name()).isEqualTo(OrderStatus.COMPLETED);
            assertThat(order.getPlacedAt()).isEqualTo(PLACED_AT);
        }
    }

    @Test
    void deliveryOrdersCompleteOnlyFromOutForDelivery() {
        for (OrderType type : new OrderType[]{OrderType.DELIVERY, OrderType.PLATFORM_DELIVERY}) {
            Order order = readyOrder(type);

            assertThatThrownBy(order::complete)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("delivery order must be out for delivery");
            order.markOutForDelivery();
            order.complete();

            assertThat(order.getStatus()).as(type.name()).isEqualTo(OrderStatus.COMPLETED);
        }
    }

    @Test
    void completedOrderCanEnterRefundRequested() {
        Order order = completedOrder(OrderType.PICKUP);

        order.requestRefund();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REFUND_REQUESTED);
    }

    @Test
    void completedOrderRejectsCancellationKitchenChangesAndRepricing() {
        Order order = completedOrder(OrderType.DELIVERY);
        UUID originalKitchen = order.getKitchenId();
        BigDecimal originalGrandTotal = order.getGrandTotal();

        assertThatThrownBy(order::cancel)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot cancel from COMPLETED");
        assertThatThrownBy(() -> order.assignKitchen(UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("kitchen cannot be assigned from COMPLETED");
        assertThatThrownBy(() -> order.reprice(BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be DRAFT but was COMPLETED");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(order.getKitchenId()).isEqualTo(originalKitchen);
        assertThat(order.getGrandTotal()).isEqualByComparingTo(originalGrandTotal);
    }

    @Test
    void completedOrderRejectsDuplicateAndFulfillmentTransitions() {
        Order order = completedOrder(OrderType.PICKUP);

        assertThatThrownBy(order::complete)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot complete from COMPLETED");
        assertThatThrownBy(order::markReady)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be PREPARING but was COMPLETED");
        assertThatThrownBy(order::markOutForDelivery)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be READY but was COMPLETED");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void databaseAndRatingEligibilitySupportCompletedStatus() throws Exception {
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);
        String eligibility = Files.readString(Path.of(
                "src/main/java/com/ikal/ops/order/service/JdbcCompletedOrderRatingEligibility.java"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("'OUT_FOR_DELIVERY','COMPLETED','CANCELLED'");
        assertThat(migration).contains("status<>'DRAFT' AND placed_at IS NOT NULL");
        assertThat(eligibility).contains("status = 'COMPLETED'");
        assertThat(eligibility).contains("customer_id = ?");
    }

    private static Order completedOrder(OrderType type) {
        Order order = readyOrder(type);
        if (type == OrderType.DELIVERY || type == OrderType.PLATFORM_DELIVERY) {
            order.markOutForDelivery();
        }
        order.complete();
        return order;
    }

    private static Order readyOrder(OrderType type) {
        boolean delivery = type == OrderType.DELIVERY || type == OrderType.PLATFORM_DELIVERY;
        BigDecimal deliveryFee = delivery ? new BigDecimal("12.0000") : BigDecimal.ZERO;
        BigDecimal grandTotal = new BigDecimal("115.0000").add(deliveryFee);
        Order order = new Order(UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), type,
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
