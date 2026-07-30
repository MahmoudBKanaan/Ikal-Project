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
class OrderSentToKitchenStatusSupportTest {
    private static final Instant PLACED_AT = Instant.parse("2026-07-14T10:00:00Z");

    @Test
    void acceptedOrderWithKitchenEntersSentToKitchen() {
        UUID kitchenId = UUID.randomUUID();
        Order order = acceptedOrder(kitchenId);

        order.sendToKitchen();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.SENT_TO_KITCHEN);
        assertThat(order.getKitchenId()).isEqualTo(kitchenId);
        assertThat(order.getPlacedAt()).isEqualTo(PLACED_AT);
    }

    @Test
    void sentToKitchenOrderCanAdvanceToPreparing() {
        Order order = sentToKitchenOrder();

        order.markPreparing();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PREPARING);
    }

    @Test
    void sentToKitchenOrderRejectsKitchenReassignmentAndCancellation() {
        Order order = sentToKitchenOrder();
        UUID originalKitchen = order.getKitchenId();

        assertThatThrownBy(() -> order.assignKitchen(UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("kitchen cannot be assigned from SENT_TO_KITCHEN");
        assertThatThrownBy(order::cancel)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot cancel from SENT_TO_KITCHEN");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SENT_TO_KITCHEN);
        assertThat(order.getKitchenId()).isEqualTo(originalKitchen);
    }

    @Test
    void sentToKitchenOrderRejectsDuplicateDispatchAndLifecycleShortcuts() {
        Order order = sentToKitchenOrder();

        assertThatThrownBy(order::sendToKitchen)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be ACCEPTED but was SENT_TO_KITCHEN");
        assertThatThrownBy(order::markReady)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be PREPARING but was SENT_TO_KITCHEN");
        assertThatThrownBy(order::markOutForDelivery)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be READY but was SENT_TO_KITCHEN");
        assertThatThrownBy(order::complete)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot complete from SENT_TO_KITCHEN");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SENT_TO_KITCHEN);
    }

    @Test
    void databaseStatusConstraintIncludesSentToKitchen() throws Exception {
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("'ACCEPTED','SENT_TO_KITCHEN','PREPARING'");
        assertThat(migration).contains("status<>'DRAFT' AND placed_at IS NOT NULL");
    }

    private static Order sentToKitchenOrder() {
        Order order = acceptedOrder(UUID.randomUUID());
        order.sendToKitchen();
        return order;
    }

    private static Order acceptedOrder(UUID kitchenId) {
        Order order = new Order(UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                kitchenId, null, UUID.randomUUID(), OrderType.DELIVERY,
                new BigDecimal("100.0000"), BigDecimal.ZERO, new BigDecimal("12.0000"),
                new BigDecimal("15.0000"), new BigDecimal("127.0000"), "SAR", null);
        order.place(PLACED_AT);
        order.accept();
        return order;
    }
}
