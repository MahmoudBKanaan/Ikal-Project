package com.ikal.ops.customer.dto;

import java.time.Instant;
import java.util.UUID;

/** Privacy-reduced approved rating exposed on the anonymous menu-item feed. */
public record PublicCustomerRatingResponse(
        UUID id,
        String displayName,
        Integer rating,
        String comment,
        Instant createdAt,
        boolean verifiedPurchase) {
}
