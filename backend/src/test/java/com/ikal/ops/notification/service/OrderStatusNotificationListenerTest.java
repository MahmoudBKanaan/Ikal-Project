package com.ikal.ops.notification.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.notification.domain.Notification;
import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.dto.LocalizedNotificationContent;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.service.OrderKitchenStatusTransition;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OrderStatusNotificationListenerTest {
    private final OrderRepository orders = mock(OrderRepository.class);
    private final CustomerRepository customers = mock(CustomerRepository.class);
    private final NotificationTemplateLookupService templates =
            mock(NotificationTemplateLookupService.class);
    private final LocalizedNotificationRenderer renderer = mock(LocalizedNotificationRenderer.class);
    private final InAppNotificationCreationService notifications =
            mock(InAppNotificationCreationService.class);
    private final CustomerPushDeliveryService push = mock(CustomerPushDeliveryService.class);
    private final Order order = mock(Order.class);
    private final Customer customer = mock(Customer.class);
    private final Notification notification = mock(Notification.class);
    private final UUID orderId = UUID.randomUUID();
    private final UUID customerId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        when(orders.findById(orderId)).thenReturn(Optional.of(order));
        when(order.isDeleted()).thenReturn(false);
        when(order.getCustomerId()).thenReturn(customerId);
        when(customers.findByIdAndDeletedAtIsNull(customerId)).thenReturn(Optional.of(customer));
        when(customer.hasAppUser()).thenReturn(true);
        when(customer.getId()).thenReturn(customerId);
        when(push.notificationsEnabled(customerId)).thenReturn(true);
        when(templates.getActive(any(), eq(NotificationChannel.IN_APP))).thenReturn(
                new NotificationTemplate("ORDER_EVENT_IN_APP", "Order", "طلب",
                        "Order update", "تحديث الطلب", NotificationChannel.IN_APP));
        when(renderer.render(any(), eq("en"), any())).thenReturn(
                new LocalizedNotificationContent("en", "Order", "Order update"));
        when(renderer.render(any(), eq("ar"), any())).thenReturn(
                new LocalizedNotificationContent("ar", "طلب", "تحديث الطلب"));
        when(notifications.create(any(), any())).thenReturn(notification);
    }

    @Test
    void pickupReadySendsPickupPush() {
        when(order.getOrderType()).thenReturn(OrderType.PICKUP);

        listener().onOrderStatusTransition(event(OrderStatus.PREPARING, OrderStatus.READY));

        verify(push).deliver(eq(notification), eq(customerId), eq("ORDER_PICKUP_READY_PUSH"),
                eq(Map.of()), eq(Map.of("type", "ORDER", "orderId", orderId.toString())));
    }

    @Test
    void deliveryReadyWaitsUntilTheOrderLeavesTheBranch() {
        when(order.getOrderType()).thenReturn(OrderType.DELIVERY);

        listener().onOrderStatusTransition(event(OrderStatus.PREPARING, OrderStatus.READY));

        verify(push, never()).deliver(any(), any(), any(), any(), any());
    }

    @Test
    void deliveryOutForDeliverySendsDeliveryPush() {
        when(order.getOrderType()).thenReturn(OrderType.DELIVERY);

        listener().onOrderStatusTransition(event(OrderStatus.READY, OrderStatus.OUT_FOR_DELIVERY));

        verify(push).deliver(eq(notification), eq(customerId),
                eq("ORDER_OUT_FOR_DELIVERY_PUSH"), eq(Map.of()), any());
    }

    @Test
    void completedOrderSendsPushForEveryFulfillmentType() {
        when(order.getOrderType()).thenReturn(OrderType.DINE_IN);

        listener().onOrderStatusTransition(event(OrderStatus.READY, OrderStatus.COMPLETED));

        verify(push).deliver(eq(notification), eq(customerId), eq("ORDER_COMPLETED_PUSH"),
                eq(Map.of()), any());
    }

    @Test
    void disabledPreferenceSuppressesAllRequestedOrderNotifications() {
        when(order.getOrderType()).thenReturn(OrderType.PICKUP);
        when(push.notificationsEnabled(customerId)).thenReturn(false);

        listener().onOrderStatusTransition(event(OrderStatus.PREPARING, OrderStatus.READY));

        verify(notifications, never()).create(any(), any());
        verify(push, never()).deliver(any(), any(), any(), any(), any());
    }

    private OrderStatusNotificationListener listener() {
        return new OrderStatusNotificationListener(
                orders, customers, templates, renderer, notifications, push);
    }

    private OrderKitchenStatusTransition event(OrderStatus from, OrderStatus to) {
        return new OrderKitchenStatusTransition(orderId, UUID.randomUUID(), from, to,
                UUID.randomUUID(), Instant.now());
    }
}
