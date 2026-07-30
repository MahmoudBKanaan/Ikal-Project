package com.ikal.ops.order.service;

import com.ikal.ops.order.dto.CreateOrderCommand;
import java.util.UUID;

/** Validates authoritative menu-item availability before an order is priced or created. */
public interface OrderItemAvailabilityValidator {
    void validate(UUID ikalCompanyId, CreateOrderCommand command);
}
