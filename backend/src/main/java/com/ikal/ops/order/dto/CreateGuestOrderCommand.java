package com.ikal.ops.order.dto;

import com.ikal.ops.order.domain.GuestOrderCustomerData;
import java.util.Objects;
import java.util.UUID;

/** Internal command for checkout without creating or linking a customer account. */
public record CreateGuestOrderCommand(
        OrderPricingRequest pricingRequest,
        UUID legalEntityId,
        UUID kitchenId,
        GuestOrderCustomerData guestCustomerData) {
    public CreateGuestOrderCommand {
        Objects.requireNonNull(pricingRequest, "pricingRequest is required");
        Objects.requireNonNull(guestCustomerData, "guestCustomerData is required");
    }
}
