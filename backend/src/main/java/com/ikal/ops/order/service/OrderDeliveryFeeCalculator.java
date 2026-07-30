package com.ikal.ops.order.service;

import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.ServerResolvedDeliveryFee;
import java.math.BigDecimal;

/** Calculates the authoritative delivery fee for an order type. */
public interface OrderDeliveryFeeCalculator {
    BigDecimal calculate(OrderType orderType, ServerResolvedDeliveryFee resolvedFee);
}
