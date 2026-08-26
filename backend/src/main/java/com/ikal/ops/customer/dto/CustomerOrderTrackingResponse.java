package com.ikal.ops.customer.dto;

import com.ikal.ops.delivery.domain.DeliveryStatus;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Customer tracking projection. Courier coordinates come only from accepted delivery updates. */
public record CustomerOrderTrackingResponse(
        UUID orderId,
        String orderNumber,
        OrderType orderType,
        OrderStatus orderStatus,
        UUID deliveryId,
        DeliveryStatus deliveryStatus,
        Instant estimatedDeliveryAt,
        BigDecimal latitude,
        BigDecimal longitude,
        Instant recordedAt) {
}
