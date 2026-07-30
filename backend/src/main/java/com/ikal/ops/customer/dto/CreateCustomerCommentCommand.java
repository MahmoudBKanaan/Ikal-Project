package com.ikal.ops.customer.dto;

import java.util.UUID;

public record CreateCustomerCommentCommand(
        UUID menuItemId,
        UUID orderId,
        String body) {
}
