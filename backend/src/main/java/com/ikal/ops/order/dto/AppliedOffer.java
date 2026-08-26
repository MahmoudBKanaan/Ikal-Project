package com.ikal.ops.order.dto;

import com.ikal.ops.common.money.MoneyValues;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/** Traceable backend-evaluated offer effect carried into quote and order snapshots. */
public record AppliedOffer(
        UUID offerId,
        String code,
        String titleEn,
        String titleAr,
        String discountType,
        BigDecimal discountValue,
        BigDecimal discountAmount,
        int priority,
        boolean combinable,
        String explanationEn,
        String explanationAr,
        Integer perCustomerLimit,
        Integer totalRedemptionLimit) {
    public AppliedOffer {
        Objects.requireNonNull(offerId, "offerId is required");
        code = requireText(code, "code");
        titleEn = requireText(titleEn, "titleEn");
        titleAr = requireText(titleAr, "titleAr");
        discountType = requireText(discountType, "discountType");
        discountValue = MoneyValues.requireNonNegative(discountValue);
        discountAmount = MoneyValues.requireNonNegative(discountAmount);
        if (discountAmount.signum() == 0) throw new IllegalArgumentException("discountAmount must be positive");
        explanationEn = requireText(explanationEn, "explanationEn");
        explanationAr = requireText(explanationAr, "explanationAr");
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
        return value.trim();
    }
}
