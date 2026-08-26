package com.ikal.ops.customer.dto;

import com.ikal.ops.customer.domain.CustomerPaymentMethod;
import com.ikal.ops.payment.domain.PaymentMethod;
import java.time.Instant;
import java.util.UUID;

/** Customer-safe projection. Provider tokens and internal references are never returned. */
public record CustomerPaymentMethodResponse(
        UUID id,
        PaymentMethod method,
        String cardBrand,
        String maskedNumber,
        Integer expiryMonth,
        Integer expiryYear,
        boolean defaultMethod,
        Instant createdAt) {
    public static CustomerPaymentMethodResponse from(CustomerPaymentMethod value) {
        return new CustomerPaymentMethodResponse(
                value.getId(), value.getMethod(), value.getCardBrand().name(),
                "•••• " + value.getLastFour(), value.getExpiryMonth(), value.getExpiryYear(),
                value.isDefaultMethod(), value.getCreatedAt());
    }
}
