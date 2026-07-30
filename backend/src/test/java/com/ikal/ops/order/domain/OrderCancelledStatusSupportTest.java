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
class OrderCancelledStatusSupportTest {
    private static final Instant PLACED_AT = Instant.parse("2026-07-14T10:00:00Z");

    @Test
    void draftCanBeCancelledWithoutAPlacementTimestamp() {
        Order order = draftOrder();

        order.cancel();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getPlacedAt()).isNull();
    }

    @Test
    void placedAndAcceptedOrdersCanBeCancelledAndRetainPlacementTimestamp() {
        Order placed = placedOrder();
        placed.cancel();
        assertThat(placed.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(placed.getPlacedAt()).isEqualTo(PLACED_AT);

        Order accepted = placedOrder();
        accepted.accept();
        accepted.cancel();
        assertThat(accepted.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(accepted.getPlacedAt()).isEqualTo(PLACED_AT);
    }

    @Test
    void cancellationIsRejectedAfterKitchenFulfillmentStarts() {
        Order order = placedOrder();
        order.accept();
        order.sendToKitchen();

        assertThatThrownBy(order::cancel)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot cancel from SENT_TO_KITCHEN");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SENT_TO_KITCHEN);
    }

    @Test
    void cancelledOrderIsTerminalAndRejectsEveryLifecycleExit() {
        Order order = draftOrder();
        order.cancel();

        assertThatThrownBy(order::cancel)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot cancel from CANCELLED");
        assertThatThrownBy(() -> order.place(PLACED_AT))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be DRAFT but was CANCELLED");
        assertThatThrownBy(order::accept)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be PLACED but was CANCELLED");
        assertThatThrownBy(order::sendToKitchen)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be ACCEPTED but was CANCELLED");
        assertThatThrownBy(order::complete)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot complete from CANCELLED");
        assertThatThrownBy(order::requestRefund)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be COMPLETED but was CANCELLED");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void cancelledOrderRejectsPricingAndRoutingMutations() {
        Order order = placedOrder();
        UUID originalKitchen = order.getKitchenId();
        BigDecimal originalGrandTotal = order.getGrandTotal();
        order.cancel();

        assertThatThrownBy(() -> order.assignKitchen(UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("kitchen cannot be assigned from CANCELLED");
        assertThatThrownBy(() -> order.reprice(BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be DRAFT but was CANCELLED");
        assertThat(order.getKitchenId()).isEqualTo(originalKitchen);
        assertThat(order.getGrandTotal()).isEqualByComparingTo(originalGrandTotal);
    }

    @Test
    void databaseSupportsCancelledWithOrWithoutPlacementTimestamp() throws Exception {
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("'COMPLETED','CANCELLED','REFUND_REQUESTED'");
        assertThat(migration).contains("OR status='CANCELLED'");
    }

    private static Order placedOrder() {
        Order order = draftOrder();
        order.place(PLACED_AT);
        return order;
    }

    private static Order draftOrder() {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), null, UUID.randomUUID(), OrderType.PICKUP,
                new BigDecimal("100.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("15.0000"), new BigDecimal("115.0000"), "SAR", null);
    }
}
