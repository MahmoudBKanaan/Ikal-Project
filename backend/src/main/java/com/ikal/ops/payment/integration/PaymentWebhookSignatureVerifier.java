package com.ikal.ops.payment.integration;

/** Throws {@link SecurityException} unless the webhook signature is cryptographically valid. */
public interface PaymentWebhookSignatureVerifier {
    void verify(String providerCode, ProviderWebhookRequest request, String signatureHeaderValue);
}
