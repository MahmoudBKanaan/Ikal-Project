package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.security.CurrentUser;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class MvpOperationsBoardKitchenRoutingTest {
    @Test
    void acceptingOrderDoesNotAutoRouteItToKitchenBoard() {
        Order order = order(UUID.randomUUID());
        order.place(Instant.parse("2026-07-14T10:00:00Z"));

        order.accept();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
    }

    @Test
    void explicitDispatchMakesAcceptedOrderKitchenVisibleWithoutSeparateTicket() {
        UUID kitchenId = UUID.randomUUID();
        Order order = order(kitchenId);
        order.place(Instant.parse("2026-07-14T10:00:00Z"));
        order.accept();

        order.sendToKitchen();

        assertThat(order.getKitchenId()).isEqualTo(kitchenId);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SENT_TO_KITCHEN);
        assertThat(Order.class.getDeclaredFields())
                .extracting(java.lang.reflect.Field::getName)
                .doesNotContain("kitchenTicketId", "ticketStatus", "ticketNumber");
    }

    @Test
    void mvpBoardCanReadKitchenOrdersByLifecycleStatus() throws Exception {
        assertThat(OrderRepository.class.getMethod(
                "findAllByKitchenIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc",
                UUID.class, OrderStatus.class).getReturnType()).isEqualTo(List.class);
        assertThat(OrderKitchenDispatchService.class.getMethod(
                "sendToKitchen", UUID.class, CurrentUser.class).getReturnType())
                .isEqualTo(OrderTransitionResult.class);
    }

    private static Order order(UUID kitchenId) {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), null, kitchenId, null,
                UUID.randomUUID(), OrderType.PICKUP, new BigDecimal("10.0000"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("10.0000"), "SAR", null);
    }
}
