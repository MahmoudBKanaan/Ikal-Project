package com.ikal.ops.order.dto;

import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Scoped management detail; guest contact data is deliberately excluded. */
public record ManagementOrderDetail(
        UUID id,
        UUID legalEntityId,
        UUID brandId,
        UUID outletId,
        UUID kitchenId,
        UUID customerId,
        UUID salesChannelId,
        OrderType orderType,
        OrderStatus status,
        BigDecimal subtotal,
        BigDecimal discountTotal,
        BigDecimal deliveryFee,
        BigDecimal taxTotal,
        BigDecimal grandTotal,
        String currency,
        String customerNote,
        Instant placedAt,
        Instant createdAt,
        List<ManagementOrderItemDetail> items) {
    public ManagementOrderDetail {
        items = List.copyOf(items);
    }
}
