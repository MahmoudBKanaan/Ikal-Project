package com.ikal.ops.order.dto;

import java.util.Objects;
import java.util.UUID;

/** Authenticated checkout command; customer identity is derived from the signed-in user. */
public record CreateCustomerOrderCommand(
        OrderPricingRequest pricingRequest,
        UUID legalEntityId,
        UUID kitchenId) {
    public CreateCustomerOrderCommand {
        Objects.requireNonNull(pricingRequest, "pricingRequest is required");
    }
}
