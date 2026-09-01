package com.ikal.ops.delivery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ikal.ops.delivery.domain.Delivery;
import com.ikal.ops.delivery.domain.DeliveryStatus;
import com.ikal.ops.delivery.dto.DeliveryAction;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import org.junit.jupiter.api.Test;

class DeliveryOrderLifecycleActionsTest {
    @Test
    void exposesOutForDeliveryOnlyWhenTheOrderCanMoveOrHasAlreadyMoved() {
        Delivery delivery = mock(Delivery.class);
        Order order = mock(Order.class);
        when(delivery.getStatus()).thenReturn(DeliveryStatus.PICKED_UP);

        when(order.getStatus()).thenReturn(OrderStatus.PLACED);
        assertThat(DefaultDeliveryManagementService.actions(delivery, order))
                .doesNotContain(DeliveryAction.OUT_FOR_DELIVERY);

        when(order.getStatus()).thenReturn(OrderStatus.READY);
        assertThat(DefaultDeliveryManagementService.actions(delivery, order))
                .contains(DeliveryAction.OUT_FOR_DELIVERY);

        when(order.getStatus()).thenReturn(OrderStatus.COMPLETED);
        assertThat(DefaultDeliveryManagementService.actions(delivery, order))
                .contains(DeliveryAction.OUT_FOR_DELIVERY);
    }
}
