package com.ikal.ops.payment.integration;

/**
 * Provider-neutral payment gateway boundary.
 *
 * <p>Implementations must use hosted checkout/tokenization, verify status with the provider,
 * and verify webhook signatures inside {@link #verifyAndParseWebhook(ProviderWebhookRequest)}.
 */
public interface PaymentProvider {
    String providerCode();
    ProviderPaymentIntentResult createPaymentIntent(ProviderPaymentIntentRequest request);
    ProviderPaymentVerification verifyPayment(String providerPaymentId);
    VerifiedProviderWebhook verifyAndParseWebhook(ProviderWebhookRequest request);
    ProviderRefundResult requestRefund(ProviderRefundRequest request);
}
