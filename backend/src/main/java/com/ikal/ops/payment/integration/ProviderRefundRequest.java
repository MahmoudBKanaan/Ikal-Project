package com.ikal.ops.payment.integration;

import java.math.BigDecimal;
import java.util.UUID;

public record ProviderRefundRequest(
        UUID paymentId, String providerPaymentId, BigDecimal amount,
        String currency, String idempotencyKey) {
    public ProviderRefundRequest {
        if (paymentId == null) throw new NullPointerException("paymentId is required");
        providerPaymentId = PaymentProviderValues.requireText(
                providerPaymentId, "providerPaymentId", 255);
        PaymentProviderValues.requireMoney(amount, "amount");
        currency = PaymentProviderValues.requireCurrency(currency);
        idempotencyKey = PaymentProviderValues.requireText(
                idempotencyKey, "idempotencyKey", 255);
    }
}
