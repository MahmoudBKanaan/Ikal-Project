package com.ikal.ops.order.dto;

import java.math.BigDecimal;
import java.util.Objects;

/** Tax rule resolved by approved backend configuration for Saudi customer orders. */
public record ServerResolvedTaxRule(BigDecimal rate, boolean deliveryFeeTaxable) {
    public static final BigDecimal SAUDI_VAT_RATE = new BigDecimal("0.15");
    private static final int MAX_RATE_SCALE = 6;

    public ServerResolvedTaxRule {
        Objects.requireNonNull(rate, "tax rate is required");
        if (rate.signum() < 0 || rate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("tax rate must be between 0 and 1");
        }
        if (rate.stripTrailingZeros().scale() > MAX_RATE_SCALE) {
            throw new IllegalArgumentException("tax rate must have at most 6 decimal places");
        }
        rate = rate.stripTrailingZeros().scale() < 0
                ? rate.setScale(0)
                : rate.stripTrailingZeros();
    }
}
