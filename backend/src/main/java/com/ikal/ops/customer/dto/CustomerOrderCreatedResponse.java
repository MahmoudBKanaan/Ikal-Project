package com.ikal.ops.customer.dto;

import com.ikal.ops.order.domain.Order;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CustomerOrderCreatedResponse(
        UUID id, String orderNumber, String status, BigDecimal grandTotal, String currency,
        Instant placedAt) {
    public static CustomerOrderCreatedResponse from(Order order) {
        return new CustomerOrderCreatedResponse(order.getId(), order.getOrderNumber(),
                order.getStatus().name(), order.getGrandTotal(), order.getCurrency(),
                order.getPlacedAt());
    }
}
