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
class OrderRefundedStatusSupportTest {
    private static final Instant PLACED_AT = Instant.parse("2026-07-14T10:00:00Z");

    @Test
    void refundRequestedOrderCanEnterRefundedAndRetainsOrderTruth() {
        Order order = refundRequestedOrder();
        UUID kitchenId = order.getKitchenId();
        BigDecimal grandTotal = order.getGrandTotal();

        order.markRefunded();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REFUNDED);
        assertThat(order.getPlacedAt()).isEqualTo(PLACED_AT);
        assertThat(order.getKitchenId()).isEqualTo(kitchenId);
        assertThat(order.getGrandTotal()).isEqualByComparingTo(grandTotal);
    }

    @Test
    void orderCannotBeMarkedRefundedBeforeRefundIsRequested() {
        Order order = completedOrder();

        assertThatThrownBy(order::markRefunded)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be REFUND_REQUESTED but was COMPLETED");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void refundedOrderRejectsDuplicateAndRefundLifecycleTransitions() {
        Order order = refundedOrder();

        assertThatThrownBy(order::markRefunded)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be REFUND_REQUESTED but was REFUNDED");
        assertThatThrownBy(order::requestRefund)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be COMPLETED but was REFUNDED");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.REFUNDED);
    }

    @Test
    void refundedOrderRejectsFulfillmentAndCancellationTransitions() {
        Order order = refundedOrder();

        assertThatThrownBy(order::cancel)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot cancel from REFUNDED");
        assertThatThrownBy(order::complete)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot complete from REFUNDED");
        assertThatThrownBy(order::markReady)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be PREPARING but was REFUNDED");
        assertThatThrownBy(order::markOutForDelivery)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be READY but was REFUNDED");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.REFUNDED);
    }

    @Test
    void refundedOrderRejectsPricingAndRoutingMutations() {
        Order order = refundedOrder();
        UUID originalKitchen = order.getKitchenId();
        BigDecimal originalGrandTotal = order.getGrandTotal();

        assertThatThrownBy(() -> order.assignKitchen(UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("kitchen cannot be assigned from REFUNDED");
        assertThatThrownBy(() -> order.reprice(BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be DRAFT but was REFUNDED");
        assertThat(order.getKitchenId()).isEqualTo(originalKitchen);
        assertThat(order.getGrandTotal()).isEqualByComparingTo(originalGrandTotal);
    }

    @Test
    void databaseAndAuditCatalogsSupportRefunded() throws Exception {
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);
        String auditService = Files.readString(
                Path.of("src/main/java/com/ikal/ops/audit/AuditService.java"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("'CANCELLED','REFUND_REQUESTED','REFUNDED'");
        assertThat(migration).contains("status<>'DRAFT' AND placed_at IS NOT NULL");
        assertThat(auditService).contains(
                "\"COMPLETED\", \"CANCELLED\", \"REFUND_REQUESTED\", \"REFUNDED\"");
        assertThat(auditService).contains(
                "\"FAILED\", \"CANCELLED\", \"REFUNDED\", \"PARTIALLY_REFUNDED\"");
    }

    private static Order refundedOrder() {
        Order order = refundRequestedOrder();
        order.markRefunded();
        return order;
    }

    private static Order refundRequestedOrder() {
        Order order = completedOrder();
        order.requestRefund();
        return order;
    }

    private static Order completedOrder() {
        Order order = new Order(UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), OrderType.PICKUP,
                new BigDecimal("100.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("15.0000"), new BigDecimal("115.0000"), "SAR", null);
        order.place(PLACED_AT);
        order.accept();
        order.sendToKitchen();
        order.markPreparing();
        order.markReady();
        order.complete();
        return order;
    }
}
