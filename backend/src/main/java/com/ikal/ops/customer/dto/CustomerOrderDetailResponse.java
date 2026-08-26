package com.ikal.ops.customer.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.order.domain.OrderItemStatus;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Customer-owned order detail without internal routing or identity fields. */
public record CustomerOrderDetailResponse(
        UUID id, String orderNumber, UUID brandId, UUID outletId,
        String outletNameEn, String outletNameAr,
        BigDecimal outletLatitude, BigDecimal outletLongitude,
        UUID salesChannelId,
        OrderType orderType, OrderStatus status,
        BigDecimal subtotal, BigDecimal discountTotal, BigDecimal deliveryFee,
        BigDecimal taxTotal, BigDecimal grandTotal, String currency,
        String customerNote, String deliveryAddressLabel, String deliveryCity,
        String deliveryDistrict, UUID deliveryCityId, UUID deliveryNeighborhoodId,
        String deliveryCityNameAr, String deliveryDistrictNameAr, String deliveryAddressLine,
        Instant placedAt, Instant createdAt,
        List<CustomerOrderItemResponse> items,
        List<AppliedOfferResponse> appliedOffers) {
    public CustomerOrderDetailResponse {
        items = List.copyOf(items);
        appliedOffers = List.copyOf(appliedOffers);
    }

    public CustomerOrderDetailResponse(UUID id, UUID brandId, UUID outletId,
            UUID salesChannelId, OrderType orderType, OrderStatus status,
            BigDecimal subtotal, BigDecimal discountTotal, BigDecimal deliveryFee,
            BigDecimal taxTotal, BigDecimal grandTotal, String currency,
            String customerNote, Instant placedAt, Instant createdAt,
            List<CustomerOrderItemResponse> items) {
        this(id, null, brandId, outletId, null, null, null, null,
                salesChannelId, orderType, status, subtotal,
                discountTotal, deliveryFee, taxTotal, grandTotal, currency, customerNote,
                null, null, null, null, null, null, null, null, placedAt, createdAt, items, List.of());
    }

    public record CustomerOrderItemResponse(
            UUID id, UUID menuItemId, String nameEn, String nameAr, int quantity,
            BigDecimal unitPrice, BigDecimal totalPrice, OrderItemStatus status,
            List<CustomerOrderModifierResponse> modifiers,
            List<CustomerOrderSpecificationResponse> specifications) {
        public CustomerOrderItemResponse {
            modifiers = List.copyOf(modifiers);
            specifications = List.copyOf(specifications);
        }

        public CustomerOrderItemResponse(
                UUID id, UUID menuItemId, String nameEn, String nameAr, int quantity,
                BigDecimal unitPrice, BigDecimal totalPrice, OrderItemStatus status,
                List<CustomerOrderModifierResponse> modifiers) {
            this(id, menuItemId, nameEn, nameAr, quantity, unitPrice, totalPrice, status,
                    modifiers, List.of());
        }
    }

    public record CustomerOrderModifierResponse(
            UUID id, UUID modifierId, String nameEn, String nameAr, BigDecimal priceDelta) { }

    public record CustomerOrderSpecificationResponse(
            UUID id, UUID specificationId, UUID optionId,
            String specificationNameEn, String specificationNameAr,
            String optionNameEn, String optionNameAr,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal priceDelta) { }

    public record AppliedOfferResponse(UUID id, String code, String titleEn, String titleAr,
            BigDecimal discountAmount, String explanationEn, String explanationAr) { }
}
