package com.ikal.ops.payment.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.domain.PaymentStatus;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class AuthoritativePaymentStatusVerifierTest {
    @Test
    void acceptsStatusObtainedFromMatchingServerToServerProviderResponse() {
        ProviderPaymentVerification verification = verification(PaymentStatus.CAPTURED);

        assertThat(AuthoritativePaymentStatusVerifier.fromProviderApi(
                payment(), verification)).isSameAs(verification);
    }

    @Test
    void rejectsProviderResponseForDifferentPaymentOrMoney() {
        Payment payment = payment();

        assertThatThrownBy(() -> AuthoritativePaymentStatusVerifier.fromProviderApi(payment,
                new ProviderPaymentVerification("another-payment", PaymentStatus.CAPTURED,
                        new BigDecimal("42.5000"), "SAR", null)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("provider payment verification is inconsistent");
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.INITIATED);
    }

    @Test
    void rejectsWebhookStatusUnlessProviderApiConfirmsTheSameStatus() {
        Payment payment = payment();
        VerifiedProviderWebhook webhook = new VerifiedProviderWebhook(
                "event-1", "provider-pay-1", PaymentStatus.CAPTURED, null);

        assertThatThrownBy(() -> AuthoritativePaymentStatusVerifier.fromTrustedWebhook(
                payment, webhook, verification(PaymentStatus.AUTHORIZED)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("provider payment webhook verification is inconsistent");
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.INITIATED);
    }

    @Test
    void acceptsSignatureVerifiedWebhookConfirmedByProviderApi() {
        ProviderPaymentVerification verification = verification(PaymentStatus.AUTHORIZED);
        VerifiedProviderWebhook webhook = new VerifiedProviderWebhook(
                "event-1", "provider-pay-1", PaymentStatus.AUTHORIZED, null);

        assertThat(AuthoritativePaymentStatusVerifier.fromTrustedWebhook(
                payment(), webhook, verification)).isSameAs(verification);
    }

    private static ProviderPaymentVerification verification(PaymentStatus status) {
        return new ProviderPaymentVerification("provider-pay-1", status,
                new BigDecimal("42.5000"), "SAR", "provider-ref-1");
    }

    private static Payment payment() {
        return new Payment(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.MADA,
                new BigDecimal("42.5000"), "SAR", "MOYASAR",
                "provider-pay-1", "provider-ref-1");
    }
}
