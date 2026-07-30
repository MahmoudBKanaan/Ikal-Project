package com.ikal.ops.order.dto;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Safe management projection; guest contact and other PII are intentionally absent. */
public record ManagementOrderSummary(
        UUID id,
        UUID legalEntityId,
        UUID brandId,
        UUID outletId,
        UUID kitchenId,
        UUID customerId,
        UUID salesChannelId,
        OrderType orderType,
        OrderStatus status,
        BigDecimal grandTotal,
        String currency,
        Instant placedAt,
        Instant createdAt) {
    public static ManagementOrderSummary from(Order order) {
        return new ManagementOrderSummary(order.getId(), order.getLegalEntityId(),
                order.getBrandId(), order.getOutletId(), order.getKitchenId(),
                order.getCustomerId(), order.getSalesChannelId(), order.getOrderType(),
                order.getStatus(), order.getGrandTotal(), order.getCurrency(),
                order.getPlacedAt(), order.getCreatedAt());
    }
}
