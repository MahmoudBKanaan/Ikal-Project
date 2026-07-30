package com.ikal.ops.order.service;

import java.util.UUID;

/** Confirms that an optional complaint order belongs to the customer and selected brand. */
public interface CustomerOrderComplaintEligibility {
    boolean isOrderOwnedByCustomerAndBrand(
            UUID orderId, UUID ikalCompanyId, UUID customerId, UUID brandId);
}
