package com.ikal.ops.customer.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Aggregate and approved reviews for one publicly available menu item. */
public record PublicMenuItemRatingFeedResponse(
        BigDecimal average,
        long total,
        Map<Integer, Long> distribution,
        List<PublicCustomerRatingResponse> ratings) {

    public PublicMenuItemRatingFeedResponse {
        distribution = Map.copyOf(distribution);
        ratings = List.copyOf(ratings);
    }
}
