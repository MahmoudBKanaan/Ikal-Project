package com.ikal.ops.customer.dto;

import java.util.UUID;

public record CreateCustomerRatingCommand(
        UUID orderId,
        UUID menuItemId,
        Integer rating,
        String comment) {
}
