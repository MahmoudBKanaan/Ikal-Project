package com.ikal.ops.order.service;

import com.ikal.ops.common.money.MoneyValues;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;

/** SKB invariant: grand total = subtotal - discounts + delivery fee + tax. */
@Service
public class DefaultOrderGrandTotalCalculator implements OrderGrandTotalCalculator {
    @Override
    public BigDecimal calculate(BigDecimal subtotal, BigDecimal discountTotal,
            BigDecimal deliveryFee, BigDecimal taxTotal) {
        BigDecimal validSubtotal = MoneyValues.requireNonNegative(subtotal);
        BigDecimal validDiscount = MoneyValues.requireNonNegative(discountTotal);
        BigDecimal validDeliveryFee = MoneyValues.requireNonNegative(deliveryFee);
        BigDecimal validTax = MoneyValues.requireNonNegative(taxTotal);

        if (validDiscount.compareTo(validSubtotal) > 0) {
            throw new IllegalArgumentException("discountTotal exceeds subtotal");
        }

        BigDecimal grandTotal = validSubtotal.subtract(validDiscount)
                .add(validDeliveryFee)
                .add(validTax);
        return MoneyValues.requireNonNegative(grandTotal);
    }
}
