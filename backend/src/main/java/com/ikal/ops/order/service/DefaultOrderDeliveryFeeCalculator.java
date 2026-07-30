package com.ikal.ops.order.service;

import com.ikal.ops.common.money.MoneyValues;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.ServerResolvedDeliveryFee;
import java.math.BigDecimal;
import java.util.Objects;
import org.springframework.stereotype.Service;

/** SKB pricing rule: delivery fees are authoritative backend values, never client totals. */
@Service
public class DefaultOrderDeliveryFeeCalculator implements OrderDeliveryFeeCalculator {
    @Override
    public BigDecimal calculate(OrderType orderType, ServerResolvedDeliveryFee resolvedFee) {
        Objects.requireNonNull(orderType, "orderType is required");
        boolean deliveryOrder = orderType == OrderType.DELIVERY
                || orderType == OrderType.PLATFORM_DELIVERY;

        if (!deliveryOrder) {
            if (resolvedFee != null && resolvedFee.amount().signum() != 0) {
                throw new IllegalArgumentException("delivery fee is not allowed for order type");
            }
            return MoneyValues.zero();
        }

        Objects.requireNonNull(resolvedFee, "resolved delivery fee is required");
        return MoneyValues.requireNonNegative(resolvedFee.amount());
    }
}
