package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.CustomerOrderTrackingResponse;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.delivery.domain.Delivery;
import com.ikal.ops.delivery.domain.DeliveryStatus;
import com.ikal.ops.delivery.repository.DeliveryRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.security.CurrentUser;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CustomerOrderTrackingServiceTest {
    @Mock private CustomerRepository customers;
    @Mock private OrderRepository orders;
    @Mock private DeliveryRepository deliveries;
    @Mock private Customer customer;
    @Mock private Order order;

    @Test
    void exposesAcceptedCourierLocationAfterManagementUpdate() {
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
        UUID customerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Instant recorded = Instant.parse("2026-08-23T10:15:00Z");
        Delivery delivery = new Delivery(
                user.ikalCompanyId(), orderId, UUID.randomUUID(), UUID.randomUUID(), recorded);
        delivery.assign(UUID.randomUUID());
        delivery.markPickedUp(Instant.parse("2026-08-23T10:00:00Z"));
        delivery.updateLocation(
                new BigDecimal("18.216400"), new BigDecimal("42.505300"), recorded);

        when(customers.findByAppUserIdAndDeletedAtIsNull(user.userId())).thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(user.ikalCompanyId());
        when(customer.getId()).thenReturn(customerId);
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, user.ikalCompanyId()))
                .thenReturn(Optional.of(order));
        when(order.belongsToCustomer(customerId)).thenReturn(true);
        when(order.getId()).thenReturn(orderId);
        when(order.getOrderNumber()).thenReturn("ORD-19");
        when(order.getOrderType()).thenReturn(OrderType.DELIVERY);
        when(order.getStatus()).thenReturn(OrderStatus.OUT_FOR_DELIVERY);
        when(deliveries.findByOrderIdAndDeletedAtIsNull(orderId)).thenReturn(Optional.of(delivery));

        CustomerOrderTrackingResponse tracking = new CustomerOrderTrackingService(
                customers, orders, deliveries)
                .getTracking(orderId, user);

        assertThat(tracking.deliveryStatus()).isEqualTo(DeliveryStatus.PICKED_UP);
        assertThat(tracking.latitude()).isEqualByComparingTo("18.216400");
        assertThat(tracking.longitude()).isEqualByComparingTo("42.505300");
        assertThat(tracking.recordedAt()).isEqualTo(recorded);
        assertThat(tracking.orderStatus()).isEqualTo(OrderStatus.OUT_FOR_DELIVERY);
    }
}
