package com.ikal.ops.order.dto;

import com.ikal.ops.common.money.MoneyValues;
import java.math.BigDecimal;

/** Delivery fee resolved by backend delivery rules or an approved platform integration. */
public record ServerResolvedDeliveryFee(BigDecimal amount) {
    public ServerResolvedDeliveryFee {
        amount = MoneyValues.requireNonNegative(amount);
    }
}
