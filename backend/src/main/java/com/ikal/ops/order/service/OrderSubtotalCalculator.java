package com.ikal.ops.order.service;

import com.ikal.ops.order.dto.ServerPricedOrderItem;
import java.math.BigDecimal;
import java.util.List;

/** Calculates authoritative order subtotal exclusively from server-resolved price snapshots. */
public interface OrderSubtotalCalculator {
    BigDecimal calculate(List<ServerPricedOrderItem> items);
}
