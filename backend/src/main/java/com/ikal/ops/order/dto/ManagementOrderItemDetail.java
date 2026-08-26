package com.ikal.ops.order.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.order.domain.OrderItemStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ManagementOrderItemDetail(
        UUID id,
        UUID menuItemId,
        UUID kitchenId,
        String kitchenNameEn,
        String kitchenNameAr,
        UUID productId,
        String nameEn,
        String nameAr,
        int quantity,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal unitPrice,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal totalPrice,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal taxSnapshot,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal discountSnapshot,
        OrderItemStatus status,
        List<ManagementOrderItemModifierDetail> modifiers,
        List<ManagementOrderItemSpecificationDetail> specifications) {
    public ManagementOrderItemDetail {
        modifiers = List.copyOf(modifiers);
        specifications = List.copyOf(specifications);
    }

    public ManagementOrderItemDetail(
            UUID id,
            UUID menuItemId,
            UUID kitchenId,
            UUID productId,
            String nameEn,
            String nameAr,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal totalPrice,
            BigDecimal taxSnapshot,
            BigDecimal discountSnapshot,
            OrderItemStatus status,
            List<ManagementOrderItemModifierDetail> modifiers) {
        this(id, menuItemId, kitchenId, null, null, productId, nameEn, nameAr, quantity, unitPrice,
                totalPrice, taxSnapshot, discountSnapshot, status, modifiers, List.of());
    }

    public ManagementOrderItemDetail(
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
        this(id, menuItemId, null, null, null, productId, nameEn, nameAr, quantity, unitPrice, totalPrice,
                BigDecimal.ZERO.setScale(4), BigDecimal.ZERO.setScale(4), status, modifiers,
                List.of());
    }
}
