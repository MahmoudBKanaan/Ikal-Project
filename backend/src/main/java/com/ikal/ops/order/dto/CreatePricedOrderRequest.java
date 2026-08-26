package com.ikal.ops.order.dto;

import com.ikal.ops.order.domain.GuestOrderCustomerData;
import java.util.Objects;
import java.util.UUID;

/** Internal order-creation context; pricing inputs remain encapsulated and server-owned. */
public record CreatePricedOrderRequest(
        OrderPricingRequest pricingRequest,
        UUID legalEntityId,
        UUID kitchenId,
        UUID customerId,
        GuestOrderCustomerData guestCustomerData,
        OrderDeliveryAddressSnapshot deliveryAddress) {
    public CreatePricedOrderRequest {
        Objects.requireNonNull(pricingRequest, "pricingRequest is required");
        if (customerId != null && guestCustomerData != null) {
            throw new IllegalArgumentException(
                    "customerId and guestCustomerData are mutually exclusive");
        }
    }

    public CreatePricedOrderRequest(OrderPricingRequest pricingRequest, UUID legalEntityId,
            UUID kitchenId, UUID customerId) {
        this(pricingRequest, legalEntityId, kitchenId, customerId, null, null);
    }

    public CreatePricedOrderRequest(OrderPricingRequest pricingRequest, UUID legalEntityId,
            UUID kitchenId, UUID customerId, GuestOrderCustomerData guestCustomerData) {
        this(pricingRequest, legalEntityId, kitchenId, customerId, guestCustomerData, null);
    }
}
