package com.ikal.ops.order.service;

import com.ikal.ops.common.money.MoneyValues;
import com.ikal.ops.order.dto.ServerValidatedDiscount;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;

/** SKB pricing rule: clients never provide the authoritative order discount total. */
@Service
public class DefaultOrderDiscountTotalCalculator implements OrderDiscountTotalCalculator {
    @Override
    public BigDecimal calculate(BigDecimal subtotal, List<ServerValidatedDiscount> discounts) {
        BigDecimal validSubtotal = MoneyValues.requireNonNegative(subtotal);
        List<ServerValidatedDiscount> validDiscounts = discounts == null ? List.of() : discounts;

        BigDecimal discountTotal = MoneyValues.zero();
        for (ServerValidatedDiscount discount : validDiscounts) {
            Objects.requireNonNull(discount, "discount is required");
            discountTotal = discountTotal.add(discount.amount());
            MoneyValues.requireFitsNumeric19_4(discountTotal);
            if (discountTotal.compareTo(validSubtotal) > 0) {
                throw new IllegalArgumentException("discountTotal exceeds subtotal");
            }
        }
        return MoneyValues.requireNonNegative(discountTotal);
    }
}
