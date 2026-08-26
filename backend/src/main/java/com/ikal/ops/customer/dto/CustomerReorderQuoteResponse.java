package com.ikal.ops.customer.dto;

import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.OrderPricingResult;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Current, server-validated cart input reconstructed from a customer-owned order. */
public record CustomerReorderQuoteResponse(
        UUID brandId, UUID outletId, UUID salesChannelId, OrderType orderType,
        String customerNote, BigDecimal subtotal, BigDecimal discountTotal,
        BigDecimal grandTotal, String currency,
        List<CustomerOrderDetailResponse.AppliedOfferResponse> appliedOffers,
        List<ReorderItemResponse> items) {
    public CustomerReorderQuoteResponse {
        appliedOffers = List.copyOf(appliedOffers);
        items = List.copyOf(items);
    }

    public static CustomerReorderQuoteResponse from(UUID brandId, UUID outletId,
            UUID salesChannelId, OrderType orderType, String customerNote,
            OrderPricingResult pricing, List<ReorderItemResponse> items) {
        return new CustomerReorderQuoteResponse(brandId, outletId, salesChannelId, orderType,
                customerNote, pricing.subtotal(), pricing.discountTotal(), pricing.grandTotal(),
                pricing.currency(), pricing.appliedOffers().stream().map(value ->
                        new CustomerOrderDetailResponse.AppliedOfferResponse(value.offerId(),
                                value.code(), value.titleEn(), value.titleAr(),
                                value.discountAmount(), value.explanationEn(),
                                value.explanationAr())).toList(), items);
    }

    public record ReorderItemResponse(UUID menuItemId, int quantity, List<UUID> modifierIds,
            List<SpecificationSelectionResponse> selections) {
        public ReorderItemResponse {
            modifierIds = List.copyOf(modifierIds);
            selections = List.copyOf(selections);
        }
    }

    public record SpecificationSelectionResponse(UUID specificationId, List<UUID> optionIds) {
        public SpecificationSelectionResponse { optionIds = List.copyOf(optionIds); }
    }
}
