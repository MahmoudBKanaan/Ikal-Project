package com.ikal.ops.order.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.domain.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Scoped management detail; guest contact data is deliberately excluded. */
public record ManagementOrderDetail(
        UUID id,
        String orderNumber,
        UUID legalEntityId,
        String legalEntityNameEn,
        String legalEntityNameAr,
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
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal subtotal,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal discountTotal,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal deliveryFee,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal taxTotal,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal grandTotal,
        String currency,
        String customerNote,
        String deliveryAddressLabel,
        String deliveryCity,
        String deliveryDistrict,
        UUID deliveryCityId,
        UUID deliveryNeighborhoodId,
        String deliveryCityNameAr,
        String deliveryDistrictNameAr,
        String deliveryAddressLine,
        BigDecimal deliveryLatitude,
        BigDecimal deliveryLongitude,
        Instant placedAt,
        Instant createdAt,
        List<ManagementOrderItemDetail> items,
        List<ManagementOrderOfferSnapshot> appliedOffers,
        Long version,
        List<OrderManagementAction> validActions) {
    public ManagementOrderDetail {
        items = List.copyOf(items);
        appliedOffers = List.copyOf(appliedOffers);
        validActions = List.copyOf(validActions);
    }

    public ManagementOrderDetail(UUID id, UUID legalEntityId, UUID brandId, UUID outletId,
            UUID kitchenId, UUID customerId, UUID salesChannelId, OrderType orderType,
            OrderStatus status, BigDecimal subtotal, BigDecimal discountTotal,
            BigDecimal deliveryFee, BigDecimal taxTotal, BigDecimal grandTotal, String currency,
            String customerNote, Instant placedAt, Instant createdAt,
            List<ManagementOrderItemDetail> items) {
        this(id, null, legalEntityId, null, null, brandId, null, null,
                outletId, null, null, kitchenId, null, null, customerId,
                salesChannelId, null, null,
                orderType, status, null, null, subtotal, discountTotal, deliveryFee, taxTotal,
                grandTotal,
                currency, customerNote, null, null, null, null, null, null, null, null, null,
                null, placedAt, createdAt, items, List.of(), null, List.of());
    }
}
