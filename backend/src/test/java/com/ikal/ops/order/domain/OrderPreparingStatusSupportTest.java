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
class OrderPreparingStatusSupportTest {
    private static final Instant PLACED_AT = Instant.parse("2026-07-14T10:00:00Z");

    @Test
    void sentToKitchenOrderEntersPreparingAndRetainsRoutingContext() {
        Order order = sentToKitchenOrder();
        UUID kitchenId = order.getKitchenId();

        order.markPreparing();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PREPARING);
        assertThat(order.getKitchenId()).isEqualTo(kitchenId);
        assertThat(order.getPlacedAt()).isEqualTo(PLACED_AT);
    }

    @Test
    void preparingOrderCanAdvanceToReady() {
        Order order = preparingOrder();

        order.markReady();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);
    }

    @Test
    void preparingOrderRejectsKitchenReassignmentCancellationAndRepricing() {
        Order order = preparingOrder();
        UUID originalKitchen = order.getKitchenId();
        BigDecimal originalGrandTotal = order.getGrandTotal();

        assertThatThrownBy(() -> order.assignKitchen(UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("kitchen cannot be assigned from PREPARING");
        assertThatThrownBy(order::cancel)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot cancel from PREPARING");
        assertThatThrownBy(() -> order.reprice(BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be DRAFT but was PREPARING");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PREPARING);
        assertThat(order.getKitchenId()).isEqualTo(originalKitchen);
        assertThat(order.getGrandTotal()).isEqualByComparingTo(originalGrandTotal);
    }

    @Test
    void preparingOrderRejectsDuplicateAndLaterLifecycleTransitions() {
        Order order = preparingOrder();

        assertThatThrownBy(order::markPreparing)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be SENT_TO_KITCHEN but was PREPARING");
        assertThatThrownBy(order::markOutForDelivery)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be READY but was PREPARING");
        assertThatThrownBy(order::complete)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot complete from PREPARING");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PREPARING);
    }

    @Test
    void databaseStatusConstraintIncludesPreparing() throws Exception {
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("'SENT_TO_KITCHEN','PREPARING','READY'");
        assertThat(migration).contains("status<>'DRAFT' AND placed_at IS NOT NULL");
    }

    private static Order preparingOrder() {
        Order order = sentToKitchenOrder();
        order.markPreparing();
        return order;
    }

    private static Order sentToKitchenOrder() {
        Order order = new Order(UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), null, UUID.randomUUID(), OrderType.DELIVERY,
                new BigDecimal("100.0000"), BigDecimal.ZERO, new BigDecimal("12.0000"),
                new BigDecimal("15.0000"), new BigDecimal("127.0000"), "SAR", null);
        order.place(PLACED_AT);
        order.accept();
        order.sendToKitchen();
        return order;
    }
}
