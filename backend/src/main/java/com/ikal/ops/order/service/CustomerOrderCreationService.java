package com.ikal.ops.order.service;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.dto.CreateCustomerOrderCommand;

/** Creates an order for the customer profile linked to the authenticated identity. */
public interface CustomerOrderCreationService {
    Order createOrder(CreateCustomerOrderCommand command);
}
