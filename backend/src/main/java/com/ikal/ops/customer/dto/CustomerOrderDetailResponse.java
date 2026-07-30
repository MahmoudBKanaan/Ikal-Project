package com.ikal.ops.customer.dto;

import com.ikal.ops.order.domain.OrderItemStatus;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Customer-owned order detail without internal routing or identity fields. */
public record CustomerOrderDetailResponse(
        UUID id, UUID brandId, UUID outletId, UUID salesChannelId,
        OrderType orderType, OrderStatus status,
        BigDecimal subtotal, BigDecimal discountTotal, BigDecimal deliveryFee,
        BigDecimal taxTotal, BigDecimal grandTotal, String currency,
        String customerNote, Instant placedAt, Instant createdAt,
        List<CustomerOrderItemResponse> items) {
    public CustomerOrderDetailResponse { items = List.copyOf(items); }

    public record CustomerOrderItemResponse(
            UUID id, UUID menuItemId, String nameEn, String nameAr, int quantity,
            BigDecimal unitPrice, BigDecimal totalPrice, OrderItemStatus status,
            List<CustomerOrderModifierResponse> modifiers) {
        public CustomerOrderItemResponse { modifiers = List.copyOf(modifiers); }
    }

    public record CustomerOrderModifierResponse(
            UUID id, UUID modifierId, String nameEn, String nameAr, BigDecimal priceDelta) { }
}
