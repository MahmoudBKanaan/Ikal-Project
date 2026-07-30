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
class OrderDraftStatusSupportTest {
    @Test
    void everyNewOrderStartsAsDraftWithoutAPlacementTimestamp() {
        Order order = draftOrder(null);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.DRAFT);
        assertThat(order.getPlacedAt()).isNull();
    }

    @Test
    void draftAllowsAuthoritativeRepricingAndKitchenAssignment() {
        Order order = draftOrder(null);
        UUID kitchenId = UUID.randomUUID();

        order.assignKitchen(kitchenId);
        order.reprice(new BigDecimal("200.0000"), new BigDecimal("20.0000"),
                BigDecimal.ZERO, new BigDecimal("30.0000"), new BigDecimal("210.0000"));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.DRAFT);
        assertThat(order.getKitchenId()).isEqualTo(kitchenId);
        assertThat(order.getSubtotal()).isEqualByComparingTo("200.0000");
        assertThat(order.getDiscountTotal()).isEqualByComparingTo("20.0000");
        assertThat(order.getTaxTotal()).isEqualByComparingTo("30.0000");
        assertThat(order.getGrandTotal()).isEqualByComparingTo("210.0000");
    }

    @Test
    void draftCanTransitionToPlacedWithTheExactTimestamp() {
        Order order = draftOrder(UUID.randomUUID());
        Instant placedAt = Instant.parse("2026-07-14T10:00:00Z");

        order.place(placedAt);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PLACED);
        assertThat(order.getPlacedAt()).isEqualTo(placedAt);
    }

    @Test
    void draftCanBeCancelledWithoutInventingAPlacementTimestamp() {
        Order order = draftOrder(null);

        order.cancel();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getPlacedAt()).isNull();
    }

    @Test
    void draftRejectsLaterLifecycleOperationsWithoutChangingState() {
        Order order = draftOrder(UUID.randomUUID());

        assertThatThrownBy(order::accept)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be PLACED but was DRAFT");
        assertThatThrownBy(order::sendToKitchen)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be ACCEPTED but was DRAFT");
        assertThatThrownBy(order::markPreparing)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be SENT_TO_KITCHEN but was DRAFT");
        assertThatThrownBy(order::markReady)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be PREPARING but was DRAFT");
        assertThatThrownBy(order::complete)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot complete from DRAFT");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.DRAFT);
        assertThat(order.getPlacedAt()).isNull();
    }

    @Test
    void databaseAllowsDraftOnlyWhenPlacedAtIsNull() throws Exception {
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("status IN('DRAFT','PLACED'");
        assertThat(migration).contains("status='DRAFT' AND placed_at IS NULL");
    }

    private static Order draftOrder(UUID kitchenId) {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                kitchenId, null, UUID.randomUUID(), OrderType.PICKUP,
                new BigDecimal("100.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("15.0000"), new BigDecimal("115.0000"), "SAR", null);
    }
}
