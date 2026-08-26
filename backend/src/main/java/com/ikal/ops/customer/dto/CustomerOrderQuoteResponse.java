package com.ikal.ops.customer.dto;

import com.ikal.ops.order.dto.OrderPricingResult;
import com.ikal.ops.order.dto.ServerResolvedTaxRule;
import com.ikal.ops.payment.domain.PaymentMethod;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Server-authoritative checkout totals and locally available payment rails. */
public record CustomerOrderQuoteResponse(
        BigDecimal subtotal,
        BigDecimal discountTotal,
        BigDecimal deliveryFee,
        BigDecimal taxTotal,
        BigDecimal grandTotal,
        String currency,
        int estimatedFulfillmentMinutes,
        List<PaymentMethod> paymentMethods,
        List<Line> lines,
        List<Offer> appliedOffers,
        BigDecimal taxRate) {
    public CustomerOrderQuoteResponse {
        paymentMethods = List.copyOf(paymentMethods);
        lines = List.copyOf(lines);
        appliedOffers = List.copyOf(appliedOffers);
        if (estimatedFulfillmentMinutes < 1) {
            throw new IllegalArgumentException("estimatedFulfillmentMinutes must be positive");
        }
        Objects.requireNonNull(taxRate, "taxRate is required");
        if (taxRate.compareTo(ServerResolvedTaxRule.SAUDI_VAT_RATE) != 0) {
            throw new IllegalArgumentException("customer order VAT rate must be 0.15");
        }
    }

    public static CustomerOrderQuoteResponse from(
            OrderPricingResult pricing,
            CreateCustomerOrderRequest request,
            int estimate,
            List<PaymentMethod> paymentMethods) {
        return from(pricing, request, estimate, paymentMethods,
                ServerResolvedTaxRule.SAUDI_VAT_RATE);
    }

    public static CustomerOrderQuoteResponse from(
            OrderPricingResult pricing,
            CreateCustomerOrderRequest request,
            int estimate,
            List<PaymentMethod> paymentMethods,
            BigDecimal taxRate) {
        Objects.requireNonNull(pricing, "pricing is required");
        Objects.requireNonNull(request, "request is required");
        if (pricing.pricedItems().size() != request.items().size()) {
            throw new IllegalStateException("quote lines are inconsistent");
        }
        List<Line> lines = java.util.stream.IntStream.range(0, request.items().size())
                .mapToObj(index -> {
                    var requested = request.items().get(index);
                    var priced = pricing.pricedItems().get(index);
                    BigDecimal unitPrice = priced.baseUnitPrice();
                    for (BigDecimal delta : priced.modifierPriceDeltas()) {
                        unitPrice = unitPrice.add(delta);
                    }
                    for (BigDecimal delta : priced.specificationPriceDeltas()) {
                        unitPrice = unitPrice.add(delta);
                    }
                    return new Line(requested.menuItemId(), requested.quantity(), unitPrice,
                            unitPrice.multiply(BigDecimal.valueOf(requested.quantity())));
                }).toList();
        return new CustomerOrderQuoteResponse(pricing.subtotal(), pricing.discountTotal(),
                pricing.deliveryFee(), pricing.taxTotal(), pricing.grandTotal(),
                pricing.currency(), estimate, paymentMethods, lines,
                pricing.appliedOffers().stream().map(value -> new Offer(
                        value.offerId(), value.code(), value.titleEn(), value.titleAr(),
                        value.discountAmount(), value.explanationEn(), value.explanationAr()))
                        .toList(),
                taxRate);
    }

    public record Line(
            UUID menuItemId, int quantity, BigDecimal unitPrice, BigDecimal totalPrice) { }

    public record Offer(UUID id, String code, String titleEn, String titleAr,
            BigDecimal discountAmount, String explanationEn, String explanationAr) { }
}
