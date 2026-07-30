package com.ikal.ops.order.service;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.dto.CreatePricedOrderRequest;

/** Transactionally creates a draft order from authoritative backend pricing. */
public interface OrderCreationService {
    Order create(CreatePricedOrderRequest request);
}
