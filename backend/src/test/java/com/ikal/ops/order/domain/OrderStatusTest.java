package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OrderStatusTest {
    @Test
    void definesExactlyTheSkbOrderStatuses() {
        assertThat(OrderStatus.values()).containsExactly(
                OrderStatus.DRAFT,
                OrderStatus.PLACED,
                OrderStatus.ACCEPTED,
                OrderStatus.SENT_TO_KITCHEN,
                OrderStatus.PREPARING,
                OrderStatus.READY,
                OrderStatus.OUT_FOR_DELIVERY,
                OrderStatus.COMPLETED,
                OrderStatus.CANCELLED,
                OrderStatus.REFUND_REQUESTED,
                OrderStatus.REFUNDED);
    }

    @Test
    void startsAsDraftAndAllowsStatusChangesOnlyThroughDomainTransitions() {
        Order order = order(OrderType.DELIVERY);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.DRAFT);
        assertThat(Arrays.stream(Order.class.getMethods()).map(method -> method.getName()))
                .doesNotContain("setStatus");

        order.place(Instant.parse("2026-07-14T10:00:00Z"));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PLACED);
        order.accept();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
        order.sendToKitchen();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SENT_TO_KITCHEN);
        order.markPreparing();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PREPARING);
        order.markReady();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);
        order.markOutForDelivery();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.OUT_FOR_DELIVERY);
        order.complete();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        order.requestRefund();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.REFUND_REQUESTED);
        order.markRefunded();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.REFUNDED);
    }

    @Test
    void cancellationIsTerminalAndRestrictedToEarlyStatuses() {
        Order cancelled = order(OrderType.PICKUP);
        cancelled.cancel();

        assertThat(cancelled.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThatThrownBy(() -> cancelled.place(Instant.now()))
                .isInstanceOf(IllegalStateException.class);

        Order preparing = order(OrderType.PICKUP);
        preparing.place(Instant.now());
        preparing.accept();
        preparing.sendToKitchen();
        preparing.markPreparing();
        assertThatThrownBy(preparing::cancel)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot cancel from PREPARING");
        assertThat(preparing.getStatus()).isEqualTo(OrderStatus.PREPARING);
    }

    @Test
    void persistsStatusAsARequiredStringAndConstrainsDatabaseValues() throws Exception {
        Column column = Order.class.getDeclaredField("status").getAnnotation(Column.class);
        Enumerated enumerated = Order.class.getDeclaredField("status")
                .getAnnotation(Enumerated.class);
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(column.name()).isEqualTo("status");
        assertThat(column.nullable()).isFalse();
        assertThat(enumerated.value()).isEqualTo(EnumType.STRING);
        assertThat(migration).contains(
                "status IN('DRAFT','PLACED','ACCEPTED','SENT_TO_KITCHEN','PREPARING','READY',"
                        + "'OUT_FOR_DELIVERY','COMPLETED','CANCELLED','REFUND_REQUESTED','REFUNDED')");
    }

    private static Order order(OrderType type) {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), null, UUID.randomUUID(), null,
                UUID.randomUUID(), type, new BigDecimal("10.00"), BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("1.50"), new BigDecimal("11.50"), "SAR", null);
    }
}
