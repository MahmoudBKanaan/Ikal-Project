package com.ikal.ops.payment.integration;

import com.ikal.ops.payment.domain.PaymentMethod;
import java.math.BigDecimal;
import java.net.URI;
import java.util.Objects;
import java.util.UUID;

/** Server-authored intent request; deliberately contains no cardholder data. */
public record ProviderPaymentIntentRequest(
        UUID paymentId, UUID orderId, BigDecimal amount, String currency,
        PaymentMethod method, URI returnUrl) {
    public ProviderPaymentIntentRequest {
        Objects.requireNonNull(paymentId, "paymentId is required");
        Objects.requireNonNull(orderId, "orderId is required");
        PaymentProviderValues.requireMoney(amount, "amount");
        currency = PaymentProviderValues.requireCurrency(currency);
        Objects.requireNonNull(method, "method is required");
        Objects.requireNonNull(returnUrl, "returnUrl is required");
        if (!returnUrl.isAbsolute() || !"https".equalsIgnoreCase(returnUrl.getScheme())) {
            throw new IllegalArgumentException("returnUrl must be absolute HTTPS");
        }
    }
}
