package com.ikal.ops.order.service;

import com.ikal.ops.order.dto.CreateOrderCommand;
import java.util.UUID;

/** Validates outlet and outlet-specific item availability before order creation. */
public interface OrderOutletAvailabilityValidator {
    void validate(UUID ikalCompanyId, CreateOrderCommand command);

    /** Revalidates only the outlet routing boundary for an existing order. */
    void validateRouting(UUID ikalCompanyId, UUID brandId, UUID outletId);
}
