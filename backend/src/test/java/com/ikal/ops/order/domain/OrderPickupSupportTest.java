package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OrderPickupSupportTest {
    @Test
    void acceptsPickupInTheServerSideOrderCreationCommand() {
        CreateOrderCommand command = new CreateOrderCommand(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null,
                "PICKUP-1001", OrderType.PICKUP, "سأستلم الطلب من الفرع",
                List.of(new CreateOrderItemCommand(
                        UUID.randomUUID(), 1, List.of(), List.of())));

        assertThat(command.orderType()).isEqualTo(OrderType.PICKUP);
        assertThat(command.customerNote()).isEqualTo("سأستلم الطلب من الفرع");
    }

    @Test
    void pickupOrderCompletesDirectlyFromReadyWithoutDeliveryDispatch() {
        Order order = readyPickupOrder();

        order.complete();

        assertThat(order.getOrderType()).isEqualTo(OrderType.PICKUP);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void pickupOrderCannotEnterOutForDeliveryAndFailedAttemptDoesNotChangeState() {
        Order order = readyPickupOrder();

        assertThatThrownBy(order::markOutForDelivery)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order type does not support delivery dispatch");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);

        order.complete();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void pickupOrderCanBeCancelledBeforeKitchenFulfillmentStarts() {
        Order draft = pickupOrder();
        draft.cancel();
        assertThat(draft.getStatus()).isEqualTo(OrderStatus.CANCELLED);

        Order placed = pickupOrder();
        placed.place(Instant.parse("2026-07-14T10:00:00Z"));
        placed.cancel();
        assertThat(placed.getStatus()).isEqualTo(OrderStatus.CANCELLED);

        Order accepted = pickupOrder();
        accepted.place(Instant.parse("2026-07-14T10:00:00Z"));
        accepted.accept();
        accepted.cancel();
        assertThat(accepted.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void databaseOrderTypeConstraintIncludesPickup() throws Exception {
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains(
                "order_type IN('PICKUP','DELIVERY','DINE_IN','DRIVE_THROUGH',"
                        + "'PLATFORM_DELIVERY')");
    }

    private static Order readyPickupOrder() {
        Order order = pickupOrder();
        order.place(Instant.parse("2026-07-14T10:00:00Z"));
        order.accept();
        order.sendToKitchen();
        order.markPreparing();
        order.markReady();
        return order;
    }

    private static Order pickupOrder() {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), null, UUID.randomUUID(), OrderType.PICKUP,
                new BigDecimal("100.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("15.0000"), new BigDecimal("115.0000"), "SAR", null);
    }
}
