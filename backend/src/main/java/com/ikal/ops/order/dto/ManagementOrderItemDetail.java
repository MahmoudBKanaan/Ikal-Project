package com.ikal.ops.order.dto;

import com.ikal.ops.order.domain.OrderItemStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ManagementOrderItemDetail(
        UUID id,
        UUID menuItemId,
        UUID productId,
        String nameEn,
        String nameAr,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal totalPrice,
        OrderItemStatus status,
        List<ManagementOrderItemModifierDetail> modifiers) {
    public ManagementOrderItemDetail {
        modifiers = List.copyOf(modifiers);
    }
}
