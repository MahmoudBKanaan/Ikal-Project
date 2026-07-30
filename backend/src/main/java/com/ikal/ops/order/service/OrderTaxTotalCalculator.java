package com.ikal.ops.order.service;

import com.ikal.ops.order.dto.ServerResolvedTaxRule;
import java.math.BigDecimal;

/** Calculates authoritative order tax using a backend-resolved tax rule. */
public interface OrderTaxTotalCalculator {
    BigDecimal calculate(
            BigDecimal subtotal,
            BigDecimal discountTotal,
            BigDecimal deliveryFee,
            ServerResolvedTaxRule taxRule);
}
