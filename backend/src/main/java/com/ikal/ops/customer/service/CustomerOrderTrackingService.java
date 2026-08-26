package com.ikal.ops.customer.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.CustomerOrderTrackingResponse;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.delivery.domain.Delivery;
import com.ikal.ops.delivery.repository.DeliveryRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerOrderTrackingService {
    private final CustomerRepository customers;
    private final OrderRepository orders;
    private final DeliveryRepository deliveries;

    public CustomerOrderTrackingService(
            CustomerRepository customers,
            OrderRepository orders,
            DeliveryRepository deliveries) {
        this.customers = Objects.requireNonNull(customers, "customers is required");
        this.orders = Objects.requireNonNull(orders, "orders is required");
        this.deliveries = Objects.requireNonNull(deliveries, "deliveries is required");
    }

    @Transactional(readOnly = true)
    public CustomerOrderTrackingResponse getTracking(UUID orderId, CurrentUser user) {
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(user, "user is required");
        Customer customer = customers.findByAppUserIdAndDeletedAtIsNull(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("order"));
        Order order = orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, user.ikalCompanyId())
                .filter(candidate -> candidate.belongsToCustomer(customer.getId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("order"));
        Delivery delivery = deliveries.findByOrderIdAndDeletedAtIsNull(order.getId()).orElse(null);
        return new CustomerOrderTrackingResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getOrderType(),
                order.getStatus(),
                delivery == null ? null : delivery.getId(),
                delivery == null ? null : delivery.getStatus(),
                delivery == null ? null : delivery.getEstimatedDeliveryAt(),
                delivery == null ? null : delivery.getLatestLatitude(),
                delivery == null ? null : delivery.getLatestLongitude(),
                delivery == null ? null : delivery.getLatestLocationAt());
    }
}
