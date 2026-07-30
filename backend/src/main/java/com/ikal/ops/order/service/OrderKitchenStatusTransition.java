package com.ikal.ops.order.service;

import com.ikal.ops.order.domain.OrderStatus;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Immutable kitchen lifecycle notification emitted inside the order transaction. */
public record OrderKitchenStatusTransition(
        UUID orderId,
        UUID kitchenId,
        OrderStatus fromStatus,
        OrderStatus toStatus,
        UUID actorId,
        Instant changedAt) {

    public OrderKitchenStatusTransition {
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(kitchenId, "kitchenId is required");
        Objects.requireNonNull(fromStatus, "fromStatus is required");
        Objects.requireNonNull(toStatus, "toStatus is required");
        Objects.requireNonNull(actorId, "actorId is required");
        Objects.requireNonNull(changedAt, "changedAt is required");
    }
}
