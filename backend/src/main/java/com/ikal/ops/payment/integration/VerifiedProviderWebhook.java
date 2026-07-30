package com.ikal.ops.payment.integration;

import com.ikal.ops.payment.domain.PaymentStatus;
import java.util.Objects;

/** Parsed event returned only after a provider adapter has verified the webhook signature. */
public record VerifiedProviderWebhook(
        String providerEventId, String providerPaymentId, PaymentStatus status,
        String providerReference) {
    public VerifiedProviderWebhook {
        providerEventId = PaymentProviderValues.requireText(
                providerEventId, "providerEventId", 255);
        providerPaymentId = PaymentProviderValues.requireText(
                providerPaymentId, "providerPaymentId", 255);
        Objects.requireNonNull(status, "status is required");
        providerReference = PaymentProviderValues.optionalText(
                providerReference, "providerReference", 255);
    }
}
