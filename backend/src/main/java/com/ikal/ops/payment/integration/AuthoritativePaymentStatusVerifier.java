package com.ikal.ops.payment.integration;

import com.ikal.ops.payment.domain.Payment;
import java.util.Objects;

/**
 * Enforces the server-side trust boundary for provider payment status.
 *
 * <p>Application services must only apply a status carried by a provider API response, or by a
 * signature-verified webhook whose status is confirmed by that response. Client-submitted status
 * values are deliberately not accepted by this boundary.
 */
public final class AuthoritativePaymentStatusVerifier {
    private AuthoritativePaymentStatusVerifier() { }

    public static ProviderPaymentVerification fromProviderApi(
            Payment payment, ProviderPaymentVerification verification) {
        Objects.requireNonNull(payment, "payment is required");
        Objects.requireNonNull(verification, "provider payment verification is required");
        if (payment.getProviderPaymentId() == null
                || !payment.getProviderPaymentId().equals(verification.providerPaymentId())
                || payment.getAmount().compareTo(verification.amount()) != 0
                || !payment.getCurrency().equalsIgnoreCase(verification.currency())) {
            throw new IllegalStateException("provider payment verification is inconsistent");
        }
        return verification;
    }

    public static ProviderPaymentVerification fromTrustedWebhook(
            Payment payment, VerifiedProviderWebhook webhook,
            ProviderPaymentVerification verification) {
        Objects.requireNonNull(webhook, "verified provider webhook is required");
        ProviderPaymentVerification authoritative = fromProviderApi(payment, verification);
        if (!webhook.providerPaymentId().equals(authoritative.providerPaymentId())
                || webhook.status() != authoritative.status()) {
            throw new IllegalStateException(
                    "provider payment webhook verification is inconsistent");
        }
        return authoritative;
    }
}
