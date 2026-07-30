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
class OrderDineInSupportTest {
    @Test
    void acceptsDineInInTheServerSideOrderCreationCommand() {
        CreateOrderCommand command = new CreateOrderCommand(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null,
                "DINE-IN-1001", OrderType.DINE_IN, "الطاولة رقم 12",
                List.of(new CreateOrderItemCommand(
                        UUID.randomUUID(), 2, List.of(), List.of())));

        assertThat(command.orderType()).isEqualTo(OrderType.DINE_IN);
        assertThat(command.customerNote()).isEqualTo("الطاولة رقم 12");
    }

    @Test
    void dineInOrderCompletesDirectlyFromReady() {
        Order order = readyDineInOrder();

        order.complete();

        assertThat(order.getOrderType()).isEqualTo(OrderType.DINE_IN);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void dineInOrderCannotEnterDeliveryDispatchAndFailedAttemptPreservesReadyState() {
        Order order = readyDineInOrder();

        assertThatThrownBy(order::markOutForDelivery)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order type does not support delivery dispatch");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);

        order.complete();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void dineInOrderSupportsEarlyCancellationButNotAfterPreparationStarts() {
        Order accepted = dineInOrder();
        accepted.place(Instant.parse("2026-07-14T10:00:00Z"));
        accepted.accept();
        accepted.cancel();
        assertThat(accepted.getStatus()).isEqualTo(OrderStatus.CANCELLED);

        Order preparing = dineInOrder();
        preparing.place(Instant.parse("2026-07-14T10:00:00Z"));
        preparing.accept();
        preparing.sendToKitchen();
        preparing.markPreparing();
        assertThatThrownBy(preparing::cancel)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot cancel from PREPARING");
        assertThat(preparing.getStatus()).isEqualTo(OrderStatus.PREPARING);
    }

    @Test
    void databaseOrderTypeConstraintIncludesDineIn() throws Exception {
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains(
                "order_type IN('PICKUP','DELIVERY','DINE_IN','DRIVE_THROUGH',"
                        + "'PLATFORM_DELIVERY')");
    }

    private static Order readyDineInOrder() {
        Order order = dineInOrder();
        order.place(Instant.parse("2026-07-14T10:00:00Z"));
        order.accept();
        order.sendToKitchen();
        order.markPreparing();
        order.markReady();
        return order;
    }

    private static Order dineInOrder() {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), null, UUID.randomUUID(), OrderType.DINE_IN,
                new BigDecimal("100.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("15.0000"), new BigDecimal("115.0000"), "SAR", null);
    }
}
