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
class OrderDeliverySupportTest {
    @Test
    void acceptsDeliveryInTheServerSideOrderCreationCommand() {
        CreateOrderCommand command = new CreateOrderCommand(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null,
                "DELIVERY-1001", OrderType.DELIVERY, "يرجى الاتصال عند الوصول",
                List.of(new CreateOrderItemCommand(
                        UUID.randomUUID(), 2, List.of(), List.of())));

        assertThat(command.orderType()).isEqualTo(OrderType.DELIVERY);
        assertThat(command.customerNote()).isEqualTo("يرجى الاتصال عند الوصول");
    }

    @Test
    void deliveryOrderIncludesServerOwnedDeliveryFeeInGrandTotal() {
        Order order = deliveryOrder();

        assertThat(order.getOrderType()).isEqualTo(OrderType.DELIVERY);
        assertThat(order.getDeliveryFee()).isEqualByComparingTo("12.0000");
        assertThat(order.getGrandTotal()).isEqualByComparingTo("127.0000");
    }

    @Test
    void deliveryOrderRequiresDispatchBeforeCompletion() {
        Order order = readyDeliveryOrder();

        assertThatThrownBy(order::complete)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("delivery order must be out for delivery");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);

        order.markOutForDelivery();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.OUT_FOR_DELIVERY);
        order.complete();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void deliveryOrderCannotDispatchBeforeItIsReady() {
        Order order = deliveryOrder();
        order.place(Instant.parse("2026-07-14T10:00:00Z"));
        order.accept();

        assertThatThrownBy(order::markOutForDelivery)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be READY but was ACCEPTED");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
    }

    @Test
    void databaseConstraintsIncludeDeliveryTypeAndDispatchStatus() throws Exception {
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains(
                "order_type IN('PICKUP','DELIVERY','DINE_IN','DRIVE_THROUGH',"
                        + "'PLATFORM_DELIVERY')");
        assertThat(migration).contains("'READY','OUT_FOR_DELIVERY','COMPLETED'");
    }

    private static Order readyDeliveryOrder() {
        Order order = deliveryOrder();
        order.place(Instant.parse("2026-07-14T10:00:00Z"));
        order.accept();
        order.sendToKitchen();
        order.markPreparing();
        order.markReady();
        return order;
    }

    private static Order deliveryOrder() {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), OrderType.DELIVERY,
                new BigDecimal("100.0000"), BigDecimal.ZERO, new BigDecimal("12.0000"),
                new BigDecimal("15.0000"), new BigDecimal("127.0000"), "SAR", null);
    }
}
