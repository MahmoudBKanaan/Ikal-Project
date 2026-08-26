package com.ikal.ops.order.dto;

import com.ikal.ops.menu.dto.ItemSpecificationValidationResult;
import com.ikal.ops.menu.dto.ModifierValidationResult;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** Immutable authoritative pricing output; all line-oriented lists share command item order. */
public record OrderPricingResult(
        List<ServerPricedOrderItem> pricedItems,
        List<ModifierValidationResult> modifierSelections,
        List<ItemSpecificationValidationResult> specificationSelections,
        BigDecimal subtotal,
        BigDecimal discountTotal,
        BigDecimal deliveryFee,
        BigDecimal taxTotal,
        BigDecimal grandTotal,
        String currency,
        List<AppliedOffer> appliedOffers) {
    public OrderPricingResult {
        pricedItems = List.copyOf(pricedItems);
        modifierSelections = List.copyOf(modifierSelections);
        specificationSelections = List.copyOf(specificationSelections);
        appliedOffers = appliedOffers == null ? List.of() : List.copyOf(appliedOffers);
        Objects.requireNonNull(subtotal, "subtotal is required");
        Objects.requireNonNull(discountTotal, "discountTotal is required");
        Objects.requireNonNull(deliveryFee, "deliveryFee is required");
        Objects.requireNonNull(taxTotal, "taxTotal is required");
        Objects.requireNonNull(grandTotal, "grandTotal is required");
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("currency is required");
        }
        currency = currency.trim().toUpperCase(java.util.Locale.ROOT);
        int lineCount = pricedItems.size();
        if (modifierSelections.size() != lineCount
                || specificationSelections.size() != lineCount) {
            throw new IllegalArgumentException("pricing line results are inconsistent");
        }
    }

    public OrderPricingResult(List<ServerPricedOrderItem> pricedItems,
            List<ModifierValidationResult> modifierSelections,
            List<ItemSpecificationValidationResult> specificationSelections,
            BigDecimal subtotal, BigDecimal discountTotal, BigDecimal deliveryFee,
            BigDecimal taxTotal, BigDecimal grandTotal, String currency) {
        this(pricedItems, modifierSelections, specificationSelections, subtotal, discountTotal,
                deliveryFee, taxTotal, grandTotal, currency, List.of());
    }
}
