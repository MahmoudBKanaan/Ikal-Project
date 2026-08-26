package com.ikal.ops.order.dto;

import com.ikal.ops.payment.domain.PaymentMethod;
import java.util.Objects;
import java.util.UUID;

/** Authenticated checkout command; customer identity is derived from the signed-in user. */
public record CreateCustomerOrderCommand(
        OrderPricingRequest pricingRequest,
        UUID kitchenId,
        UUID deliveryAddressId,
        PaymentMethod paymentMethod) {
    public CreateCustomerOrderCommand {
        Objects.requireNonNull(pricingRequest, "pricingRequest is required");
    }

    public CreateCustomerOrderCommand(OrderPricingRequest pricingRequest, UUID kitchenId) {
        this(pricingRequest, kitchenId, null, PaymentMethod.CASH);
    }

    public CreateCustomerOrderCommand(
            OrderPricingRequest pricingRequest, UUID kitchenId, UUID deliveryAddressId) {
        this(pricingRequest, kitchenId, deliveryAddressId, PaymentMethod.CASH);
    }
}
