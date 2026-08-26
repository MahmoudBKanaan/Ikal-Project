package com.ikal.ops.order.service;

import java.util.UUID;

/** Applies explicit offer redemption lifecycle transitions. */
public interface OfferRedemptionLifecycleService {
    void reverseForOrder(UUID orderId);

    OfferRedemptionLifecycleService NONE = orderId -> { };
}
