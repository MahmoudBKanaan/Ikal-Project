package com.ikal.ops.customer.dto;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentMethod;
import java.math.BigDecimal;
import java.util.UUID;

/** Customer-safe, server-owned projection of the latest payment attempt for an order. */
public record CustomerPaymentResponse(
        UUID id,
        UUID orderId,
        String status,
        String providerReference,
        BigDecimal amount,
        String currency,
        PaymentMethod paymentMethod) {

    public static CustomerPaymentResponse from(Payment payment) {
        return new CustomerPaymentResponse(payment.getId(), payment.getOrderId(),
                payment.getStatus().name(), payment.getProviderReference(), payment.getAmount(),
                payment.getCurrency(), payment.getMethod());
    }

    /** No payment row is a real server state, not evidence of success or failure. */
    public static CustomerPaymentResponse notStarted(Order order) {
        return new CustomerPaymentResponse(null, order.getId(), "NOT_STARTED", null,
                order.getGrandTotal(), order.getCurrency(), null);
    }
}
