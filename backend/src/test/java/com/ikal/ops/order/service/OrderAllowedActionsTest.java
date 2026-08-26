package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.OrderManagementAction;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrderAllowedActionsTest {
    @Test
    void publishesOnlyLegalDeliveryActionsAtEveryStep() {
        Order order = order(OrderType.DELIVERY);
        order.place(Instant.parse("2026-08-17T12:00:00Z"));
        assertThat(OrderAllowedActions.forOrder(order)).containsExactly(
                OrderManagementAction.ACCEPT, OrderManagementAction.CANCEL);
        order.accept();
        assertThat(OrderAllowedActions.forOrder(order)).containsExactly(
                OrderManagementAction.SEND_TO_KITCHEN, OrderManagementAction.CANCEL);
        order.sendToKitchen();
        assertThat(OrderAllowedActions.forOrder(order)).containsExactly(
                OrderManagementAction.MARK_PREPARING);
        order.markPreparing();
        assertThat(OrderAllowedActions.forOrder(order)).containsExactly(
                OrderManagementAction.MARK_READY);
        order.markReady();
        assertThat(OrderAllowedActions.forOrder(order)).containsExactly(
                OrderManagementAction.OUT_FOR_DELIVERY);
        order.markOutForDelivery();
        assertThat(OrderAllowedActions.forOrder(order)).containsExactly(
                OrderManagementAction.COMPLETE);
        order.complete();
        assertThat(OrderAllowedActions.forOrder(order)).isEmpty();
    }

    @Test
    void pickupCompletesDirectlyFromReady() {
        Order order = order(OrderType.PICKUP);
        order.place(Instant.parse("2026-08-17T12:00:00Z"));
        order.accept();
        order.sendToKitchen();
        order.markPreparing();
        order.markReady();
        assertThat(OrderAllowedActions.forOrder(order)).containsExactly(
                OrderManagementAction.COMPLETE);
    }

    private static Order order(OrderType type) {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), null, UUID.randomUUID(), null,
                UUID.randomUUID(), type, BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.TEN, "SAR", null);
    }
}
