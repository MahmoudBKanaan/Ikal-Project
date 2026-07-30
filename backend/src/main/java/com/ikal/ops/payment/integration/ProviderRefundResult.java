package com.ikal.ops.payment.integration;

import com.ikal.ops.payment.domain.PaymentStatus;
import java.math.BigDecimal;
import java.util.Objects;

public record ProviderRefundResult(
        String providerRefundId, PaymentStatus status, BigDecimal refundedAmount,
        String currency) {
    public ProviderRefundResult {
        providerRefundId = PaymentProviderValues.requireText(
                providerRefundId, "providerRefundId", 255);
        Objects.requireNonNull(status, "status is required");
        if (status != PaymentStatus.REFUNDED && status != PaymentStatus.PARTIALLY_REFUNDED) {
            throw new IllegalArgumentException("refund status is invalid");
        }
        PaymentProviderValues.requireMoney(refundedAmount, "refundedAmount");
        currency = PaymentProviderValues.requireCurrency(currency);
    }
}
