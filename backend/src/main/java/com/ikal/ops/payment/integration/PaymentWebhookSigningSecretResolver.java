package com.ikal.ops.payment.integration;

/**
 * Resolves a fresh transient copy of a provider webhook signing secret from an external secret
 * store. Implementations must never persist or log the returned bytes.
 */
public interface PaymentWebhookSigningSecretResolver {
    byte[] resolveSigningSecret(String providerCode);
}
