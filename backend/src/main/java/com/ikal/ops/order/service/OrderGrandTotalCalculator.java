package com.ikal.ops.order.service;

import java.math.BigDecimal;

/** Calculates the authoritative final amount payable for an order. */
public interface OrderGrandTotalCalculator {
    BigDecimal calculate(
            BigDecimal subtotal,
            BigDecimal discountTotal,
            BigDecimal deliveryFee,
            BigDecimal taxTotal);
}
