package com.ikal.ops.payment.integration;

import java.net.URI;

/** Hosted-checkout result containing references only. */
public record ProviderPaymentIntentResult(
        String providerPaymentId, String providerReference, URI checkoutUrl) {
    public ProviderPaymentIntentResult {
        providerPaymentId = PaymentProviderValues.requireText(
                providerPaymentId, "providerPaymentId", 255);
        providerReference = PaymentProviderValues.optionalText(
                providerReference, "providerReference", 255);
        if (checkoutUrl == null || !checkoutUrl.isAbsolute()
                || !"https".equalsIgnoreCase(checkoutUrl.getScheme())) {
            throw new IllegalArgumentException("checkoutUrl must be absolute HTTPS");
        }
    }
}
