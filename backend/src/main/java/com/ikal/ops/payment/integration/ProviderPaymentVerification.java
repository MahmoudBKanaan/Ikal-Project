package com.ikal.ops.payment.integration;

import com.ikal.ops.payment.domain.PaymentStatus;
import java.math.BigDecimal;
import java.util.Objects;

/** Status and money returned by a server-to-server provider verification call. */
public record ProviderPaymentVerification(
        String providerPaymentId, PaymentStatus status, BigDecimal amount,
        String currency, String providerReference) {
    public ProviderPaymentVerification {
        providerPaymentId = PaymentProviderValues.requireText(
                providerPaymentId, "providerPaymentId", 255);
        Objects.requireNonNull(status, "status is required");
        PaymentProviderValues.requireMoney(amount, "amount");
        currency = PaymentProviderValues.requireCurrency(currency);
        providerReference = PaymentProviderValues.optionalText(
                providerReference, "providerReference", 255);
    }
}
