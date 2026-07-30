package com.ikal.ops.order.service;

import java.util.UUID;

/** Order-owned boundary used by customer ratings without exposing Order persistence. */
public interface CompletedOrderRatingEligibility {
    boolean isCompletedOrderOwnedBy(UUID orderId, UUID ikalCompanyId, UUID customerId);
}
