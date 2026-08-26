package com.ikal.ops.rating.dto;

import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.customer.domain.RatingStatus;
import java.util.UUID;

public record RatingSearchQuery(UUID customerId, UUID orderId, UUID menuItemId, UUID brandId,
        UUID outletId, UUID kitchenId, RatingStatus status, Integer score, boolean reportedOnly,
        PaginationRequest pagination) {
    public RatingSearchQuery { if(score != null && (score < 1 || score > 5)) throw new IllegalArgumentException("score must be between 1 and 5"); }
}
