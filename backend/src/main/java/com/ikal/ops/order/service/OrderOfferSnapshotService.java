package com.ikal.ops.order.service;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.dto.AppliedOffer;
import java.util.List;
import java.util.UUID;

/** Commits immutable offer effects and atomically consumes campaign limits. */
public interface OrderOfferSnapshotService {
    void persist(Order order, UUID customerId, List<AppliedOffer> offers);

    OrderOfferSnapshotService NONE = (order, customerId, offers) -> { };
}
