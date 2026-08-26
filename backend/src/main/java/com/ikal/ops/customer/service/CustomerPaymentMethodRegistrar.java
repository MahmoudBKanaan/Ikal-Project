package com.ikal.ops.customer.service;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.integration.ProviderPaymentVerification;
import java.util.UUID;

/** Trusted server-side bridge from verified provider metadata into the customer vault. */
public interface CustomerPaymentMethodRegistrar {
    CustomerPaymentMethodRegistrar NONE = (payment, order, verification, actorId) -> { };

    void registerVerified(Payment payment, Order order,
            ProviderPaymentVerification verification, UUID actorId);
}
