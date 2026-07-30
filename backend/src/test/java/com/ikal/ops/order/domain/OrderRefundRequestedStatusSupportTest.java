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
class OrderRefundRequestedStatusSupportTest {
    private static final Instant PLACED_AT = Instant.parse("2026-07-14T10:00:00Z");

    @Test
    void completedOrderCanEnterRefundRequested() {
        Order order = completedOrder();

        order.requestRefund();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REFUND_REQUESTED);
        assertThat(order.getPlacedAt()).isEqualTo(PLACED_AT);
    }

    @Test
    void refundRequestedOrderCanAdvanceToRefunded() {
        Order order = refundRequestedOrder();

        order.markRefunded();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REFUNDED);
    }

    @Test
    void refundCannotBeRequestedBeforeCompletion() {
        Order order = readyOrder();

        assertThatThrownBy(order::requestRefund)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be COMPLETED but was READY");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);
    }

    @Test
    void refundRequestedOrderRejectsDuplicateRequestCancellationAndCompletion() {
        Order order = refundRequestedOrder();

        assertThatThrownBy(order::requestRefund)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be COMPLETED but was REFUND_REQUESTED");
        assertThatThrownBy(order::cancel)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot cancel from REFUND_REQUESTED");
        assertThatThrownBy(order::complete)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot complete from REFUND_REQUESTED");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.REFUND_REQUESTED);
    }

    @Test
    void refundRequestedOrderRejectsPricingRoutingAndFulfillmentMutations() {
        Order order = refundRequestedOrder();
        UUID originalKitchen = order.getKitchenId();
        BigDecimal originalGrandTotal = order.getGrandTotal();

        assertThatThrownBy(() -> order.assignKitchen(UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("kitchen cannot be assigned from REFUND_REQUESTED");
        assertThatThrownBy(() -> order.reprice(BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be DRAFT but was REFUND_REQUESTED");
        assertThatThrownBy(order::markOutForDelivery)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be READY but was REFUND_REQUESTED");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.REFUND_REQUESTED);
        assertThat(order.getKitchenId()).isEqualTo(originalKitchen);
        assertThat(order.getGrandTotal()).isEqualByComparingTo(originalGrandTotal);
    }

    @Test
    void databaseAndAuditCatalogSupportRefundRequested() throws Exception {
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
    }

    private static Order refundRequestedOrder() {
        Order order = completedOrder();
        order.requestRefund();
        return order;
    }

    private static Order completedOrder() {
        Order order = readyOrder();
        order.complete();
        return order;
    }

    private static Order readyOrder() {
        Order order = new Order(UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), OrderType.PICKUP,
                new BigDecimal("100.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("15.0000"), new BigDecimal("115.0000"), "SAR", null);
        order.place(PLACED_AT);
        order.accept();
        order.sendToKitchen();
        order.markPreparing();
        order.markReady();
        return order;
    }
}
