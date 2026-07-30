package com.ikal.ops.customer.dto;

import com.ikal.ops.customer.domain.CustomerRating;
import com.ikal.ops.customer.domain.RatingStatus;
import java.time.Instant;
import java.util.UUID;

public record CustomerRatingResponse(
        UUID id,
        UUID orderId,
        UUID menuItemId,
        Integer rating,
        String comment,
        RatingStatus status,
        Instant createdAt) {

    public static CustomerRatingResponse from(CustomerRating rating) {
        return new CustomerRatingResponse(
                rating.getId(), rating.getOrderId(), rating.getMenuItemId(), rating.getRating(),
                rating.getComment(), rating.getStatus(), rating.getCreatedAt());
    }
}
