package com.ikal.ops.order.service;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.dto.CreateGuestOrderCommand;

/** Creates an order without implicitly creating a customer identity. */
public interface GuestOrderCreationService {
    Order createGuestOrder(CreateGuestOrderCommand command);
}
