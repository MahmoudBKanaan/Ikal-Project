package com.ikal.ops.payment.integration;

import com.ikal.ops.payment.domain.PaymentStatus;
import java.math.BigDecimal;
import java.util.Objects;

/** Status and money returned by a server-to-server provider verification call. */
public record ProviderPaymentVerification(
        String providerPaymentId, PaymentStatus status, BigDecimal amount,
        String currency, String providerReference, String providerPaymentMethodId,
        String cardBrand, String lastFour, Integer expiryMonth, Integer expiryYear) {
    public ProviderPaymentVerification(String providerPaymentId, PaymentStatus status,
            BigDecimal amount, String currency, String providerReference) {
        this(providerPaymentId, status, amount, currency, providerReference,
                null, null, null, null, null);
    }

    public ProviderPaymentVerification {
        providerPaymentId = PaymentProviderValues.requireText(
                providerPaymentId, "providerPaymentId", 255);
        Objects.requireNonNull(status, "status is required");
        PaymentProviderValues.requireMoney(amount, "amount");
        currency = PaymentProviderValues.requireCurrency(currency);
        providerReference = PaymentProviderValues.optionalText(
                providerReference, "providerReference", 255);
        providerPaymentMethodId = PaymentProviderValues.optionalText(
                providerPaymentMethodId, "providerPaymentMethodId", 255);
        cardBrand = PaymentProviderValues.optionalText(cardBrand, "cardBrand", 40);
        if (providerPaymentMethodId == null) {
            if (cardBrand != null || lastFour != null || expiryMonth != null || expiryYear != null) {
                throw new IllegalArgumentException(
                        "card metadata requires providerPaymentMethodId");
            }
        } else {
            if (cardBrand == null || lastFour == null || !lastFour.matches("[0-9]{4}")) {
                throw new IllegalArgumentException("verified card metadata is incomplete");
            }
            if ((expiryMonth == null) != (expiryYear == null)
                    || (expiryMonth != null && (expiryMonth < 1 || expiryMonth > 12
                            || expiryYear < 2020 || expiryYear > 2200))) {
                throw new IllegalArgumentException("verified card expiry is invalid");
            }
        }
    }
}
