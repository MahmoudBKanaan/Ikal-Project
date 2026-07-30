package com.ikal.ops.order.service;

import java.util.UUID;

/** Validates that an assigned kitchen can fulfill an order for its brand and outlet. */
public interface OrderKitchenAvailabilityValidator {
    void validate(
            UUID ikalCompanyId,
            UUID brandId,
            UUID outletId,
            UUID kitchenId);
}
