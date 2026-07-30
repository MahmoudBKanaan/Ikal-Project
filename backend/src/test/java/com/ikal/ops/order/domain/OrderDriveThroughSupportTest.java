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
class OrderDriveThroughSupportTest {
    @Test
    void acceptsDriveThroughInTheServerSideOrderCreationCommand() {
        CreateOrderCommand command = new CreateOrderCommand(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null,
                "DRIVE-THROUGH-1001", OrderType.DRIVE_THROUGH,
                "السيارة البيضاء عند نافذة الاستلام",
                List.of(new CreateOrderItemCommand(
                        UUID.randomUUID(), 1, List.of(), List.of())));

        assertThat(command.orderType()).isEqualTo(OrderType.DRIVE_THROUGH);
        assertThat(command.customerNote()).isEqualTo("السيارة البيضاء عند نافذة الاستلام");
    }

    @Test
    void driveThroughOrderCompletesDirectlyFromReady() {
        Order order = readyDriveThroughOrder();

        order.complete();

        assertThat(order.getOrderType()).isEqualTo(OrderType.DRIVE_THROUGH);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void driveThroughOrderCannotEnterDeliveryDispatchAndFailurePreservesReadyState() {
        Order order = readyDriveThroughOrder();

        assertThatThrownBy(order::markOutForDelivery)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order type does not support delivery dispatch");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);

        order.complete();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void driveThroughOrderSupportsEarlyCancellationButNotAfterKitchenDispatch() {
        Order placed = driveThroughOrder();
        placed.place(Instant.parse("2026-07-14T10:00:00Z"));
        placed.cancel();
        assertThat(placed.getStatus()).isEqualTo(OrderStatus.CANCELLED);

        Order sentToKitchen = driveThroughOrder();
        sentToKitchen.place(Instant.parse("2026-07-14T10:00:00Z"));
        sentToKitchen.accept();
        sentToKitchen.sendToKitchen();
        assertThatThrownBy(sentToKitchen::cancel)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot cancel from SENT_TO_KITCHEN");
        assertThat(sentToKitchen.getStatus()).isEqualTo(OrderStatus.SENT_TO_KITCHEN);
    }

    @Test
    void databaseOrderTypeConstraintIncludesDriveThrough() throws Exception {
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains(
                "order_type IN('PICKUP','DELIVERY','DINE_IN','DRIVE_THROUGH',"
                        + "'PLATFORM_DELIVERY')");
    }

    private static Order readyDriveThroughOrder() {
        Order order = driveThroughOrder();
        order.place(Instant.parse("2026-07-14T10:00:00Z"));
        order.accept();
        order.sendToKitchen();
        order.markPreparing();
        order.markReady();
        return order;
    }

    private static Order driveThroughOrder() {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), null, UUID.randomUUID(), OrderType.DRIVE_THROUGH,
                new BigDecimal("100.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("15.0000"), new BigDecimal("115.0000"), "SAR", null);
    }
}
