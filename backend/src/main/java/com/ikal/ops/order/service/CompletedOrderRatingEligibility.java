package com.ikal.ops.order.service;

import java.util.Optional;
import java.util.UUID;

/** Order-owned boundary used by customer ratings without exposing Order persistence. */
public interface CompletedOrderRatingEligibility {
    boolean isCompletedOrderOwnedBy(UUID orderId, UUID ikalCompanyId, UUID customerId);

    boolean isCompletedOwnedOrderContainingMenuItem(
            UUID orderId, UUID ikalCompanyId, UUID customerId, UUID menuItemId);

    Optional<UUID> findEligibleCompletedOrderForMenuItem(
            UUID ikalCompanyId, UUID customerId, UUID menuItemId);

    boolean hasCompletedOrderRatingForMenuItem(
            UUID ikalCompanyId, UUID customerId, UUID menuItemId);
}
