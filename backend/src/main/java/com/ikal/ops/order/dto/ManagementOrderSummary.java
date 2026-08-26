package com.ikal.ops.order.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.domain.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.ikal.ops.order.service.OrderAllowedActions;

/** Safe management projection; guest contact and other PII are intentionally absent. */
public record ManagementOrderSummary(
        UUID id,
        String orderNumber,
        UUID legalEntityId,
        UUID brandId,
        String brandNameEn,
        String brandNameAr,
        UUID outletId,
        String outletNameEn,
        String outletNameAr,
        UUID kitchenId,
        String kitchenNameEn,
        String kitchenNameAr,
        UUID customerId,
        UUID salesChannelId,
        String salesChannelNameEn,
        String salesChannelNameAr,
        OrderType orderType,
        OrderStatus status,
        PaymentMethod paymentMethod,
        PaymentStatus paymentStatus,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal grandTotal,
        String currency,
        Instant placedAt,
        Instant createdAt,
        Instant preparationStartedAt,
        Instant preparationDueAt,
        Integer preparationDurationMinutes,
        Long version,
        List<OrderManagementAction> validActions) {
    public ManagementOrderSummary {
        validActions = List.copyOf(validActions);
    }

    public static ManagementOrderSummary from(Order order) {
        return from(order,
                fallback(order.getBrandId()), fallback(order.getBrandId()),
                fallback(order.getOutletId()), fallback(order.getOutletId()),
                order.getKitchenId() == null ? null : order.getKitchenId().toString(),
                order.getKitchenId() == null ? null : order.getKitchenId().toString(),
                fallback(order.getSalesChannelId()), fallback(order.getSalesChannelId()));
    }

    public static ManagementOrderSummary from(
            Order order,
            String brandNameEn,
            String brandNameAr,
            String outletNameEn,
            String outletNameAr,
            String kitchenNameEn,
            String kitchenNameAr,
            String salesChannelNameEn,
            String salesChannelNameAr) {
        return from(order, brandNameEn, brandNameAr, outletNameEn, outletNameAr,
                kitchenNameEn, kitchenNameAr, salesChannelNameEn, salesChannelNameAr,
                null, null);
    }

    public static ManagementOrderSummary from(
            Order order,
            String brandNameEn,
            String brandNameAr,
            String outletNameEn,
            String outletNameAr,
            String kitchenNameEn,
            String kitchenNameAr,
            String salesChannelNameEn,
            String salesChannelNameAr,
            PaymentMethod paymentMethod,
            PaymentStatus paymentStatus) {
        return new ManagementOrderSummary(order.getId(), order.getOrderNumber(),
                order.getLegalEntityId(),
                order.getBrandId(), brandNameEn, brandNameAr,
                order.getOutletId(), outletNameEn, outletNameAr,
                order.getKitchenId(), kitchenNameEn, kitchenNameAr,
                order.getCustomerId(), order.getSalesChannelId(),
                salesChannelNameEn, salesChannelNameAr, order.getOrderType(),
                order.getStatus(), paymentMethod, paymentStatus,
                order.getGrandTotal(), order.getCurrency(),
                order.getPlacedAt(), order.getCreatedAt(), order.getPreparationStartedAt(),
                order.getPreparationDueAt(), order.getPreparationDurationMinutes(), order.getVersion(),
                OrderAllowedActions.forOrder(order));
    }

    private static String fallback(UUID id) {
        return "Unavailable";
    }
}
