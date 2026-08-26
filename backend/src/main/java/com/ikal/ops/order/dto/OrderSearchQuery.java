package com.ikal.ops.order.dto;

import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderType;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Bounded management order-search filters. */
public record OrderSearchQuery(
        UUID legalEntityId,
        UUID brandId,
        UUID outletId,
        UUID kitchenId,
        UUID customerId,
        UUID salesChannelId,
        OrderStatus status,
        boolean operationalOnly,
        OrderType orderType,
        Instant placedFrom,
        Instant placedTo,
        String customerQuery,
        PaginationRequest pagination) {
    public OrderSearchQuery {
        Objects.requireNonNull(pagination, "pagination is required");
        if (placedFrom != null && placedTo != null && placedFrom.isAfter(placedTo)) {
            throw new IllegalArgumentException("placedFrom must not be after placedTo");
        }
    }

    public OrderSearchQuery(UUID legalEntityId, UUID brandId, UUID outletId, UUID kitchenId,
            UUID customerId, UUID salesChannelId, OrderStatus status, OrderType orderType,
            Instant placedFrom, Instant placedTo, PaginationRequest pagination) {
        this(legalEntityId, brandId, outletId, kitchenId, customerId, salesChannelId,
                status, false, orderType, placedFrom, placedTo, null, pagination);
    }

    public OrderSearchQuery(UUID legalEntityId, UUID brandId, UUID outletId, UUID kitchenId,
            UUID customerId, UUID salesChannelId, OrderStatus status, OrderType orderType,
            Instant placedFrom, Instant placedTo, String customerQuery,
            PaginationRequest pagination) {
        this(legalEntityId, brandId, outletId, kitchenId, customerId, salesChannelId,
                status, false, orderType, placedFrom, placedTo, customerQuery, pagination);
    }
}
