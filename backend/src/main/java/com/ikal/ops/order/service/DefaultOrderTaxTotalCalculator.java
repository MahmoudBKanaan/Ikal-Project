package com.ikal.ops.order.service;

import com.ikal.ops.common.money.MoneyConstants;
import com.ikal.ops.common.money.MoneyValues;
import com.ikal.ops.order.dto.ServerResolvedTaxRule;
import java.math.BigDecimal;
import java.util.Objects;
import org.springframework.stereotype.Service;

/** SKB pricing rule: tax is calculated by the backend, never accepted as a client total. */
@Service
public class DefaultOrderTaxTotalCalculator implements OrderTaxTotalCalculator {
    @Override
    public BigDecimal calculate(BigDecimal subtotal, BigDecimal discountTotal,
            BigDecimal deliveryFee, ServerResolvedTaxRule taxRule) {
        BigDecimal validSubtotal = MoneyValues.requireNonNegative(subtotal);
        BigDecimal validDiscount = MoneyValues.requireNonNegative(discountTotal);
        BigDecimal validDeliveryFee = MoneyValues.requireNonNegative(deliveryFee);
        Objects.requireNonNull(taxRule, "tax rule is required");

        if (validDiscount.compareTo(validSubtotal) > 0) {
            throw new IllegalArgumentException("discountTotal exceeds subtotal");
        }

        BigDecimal taxableBase = validSubtotal.subtract(validDiscount);
        if (taxRule.deliveryFeeTaxable()) {
            taxableBase = taxableBase.add(validDeliveryFee);
        }
        MoneyValues.requireFitsNumeric19_4(taxableBase);

        BigDecimal taxTotal = taxableBase.multiply(taxRule.rate())
                .setScale(MoneyConstants.SCALE, MoneyConstants.DEFAULT_ROUNDING);
        return MoneyValues.requireNonNegative(taxTotal);
    }
}
