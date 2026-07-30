package com.ikal.ops.order.dto;

import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderType;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Allowlisted filters for authenticated customer self-service order history. */
public record CustomerOrderSearchQuery(
        UUID brandId,
        OrderStatus status,
        OrderType orderType,
        Instant placedFrom,
        Instant placedTo,
        PaginationRequest pagination) {
    public CustomerOrderSearchQuery {
        Objects.requireNonNull(pagination, "pagination is required");
        if (placedFrom != null && placedTo != null && placedFrom.isAfter(placedTo)) {
            throw new IllegalArgumentException("placedFrom must not be after placedTo");
        }
    }

    public static CustomerOrderSearchQuery unfiltered(PaginationRequest pagination) {
        return new CustomerOrderSearchQuery(null, null, null, null, null, pagination);
    }
}
