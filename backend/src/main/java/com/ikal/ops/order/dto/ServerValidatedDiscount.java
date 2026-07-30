package com.ikal.ops.order.dto;

import com.ikal.ops.common.money.MoneyValues;
import java.math.BigDecimal;

/** A discount amount produced after the backend has validated the applicable rule. */
public record ServerValidatedDiscount(BigDecimal amount) {
    public ServerValidatedDiscount {
        amount = MoneyValues.requireNonNegative(amount);
    }
}
