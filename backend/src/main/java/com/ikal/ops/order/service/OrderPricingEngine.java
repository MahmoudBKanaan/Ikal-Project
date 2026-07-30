package com.ikal.ops.order.service;

import com.ikal.ops.order.dto.OrderPricingRequest;
import com.ikal.ops.order.dto.OrderPricingResult;

/** Produces all authoritative order prices and totals from server-owned data. */
public interface OrderPricingEngine {
    OrderPricingResult price(OrderPricingRequest request);
}
