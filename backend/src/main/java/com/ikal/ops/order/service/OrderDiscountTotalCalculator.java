package com.ikal.ops.order.service;

import com.ikal.ops.order.dto.ServerValidatedDiscount;
import java.math.BigDecimal;
import java.util.List;

/** Calculates the authoritative discount total from backend-validated discounts. */
public interface OrderDiscountTotalCalculator {
    BigDecimal calculate(BigDecimal subtotal, List<ServerValidatedDiscount> discounts);
}
