package com.ikal.ops.payment.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.domain.PaymentStatus;
import java.math.BigDecimal;
import java.net.URI;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PaymentProviderContractTest {
    @Test
    void exposesHostedCheckoutVerificationSignedWebhookAndRefundOperations() throws Exception {
        assertThat(Arrays.stream(PaymentProvider.class.getDeclaredMethods())
                .map(method -> method.getName()))
                .containsExactlyInAnyOrder("providerCode", "createPaymentIntent",
                        "verifyPayment", "verifyAndParseWebhook", "requestRefund");
        assertThat(PaymentProvider.class.getMethod(
                "verifyAndParseWebhook", ProviderWebhookRequest.class).getReturnType())
                .isEqualTo(VerifiedProviderWebhook.class);
    }

    @Test
    void intentUsesServerMoneyAndHttpsHostedCheckoutWithoutSensitiveFields() {
        ProviderPaymentIntentRequest request = new ProviderPaymentIntentRequest(
                UUID.randomUUID(), UUID.randomUUID(), new BigDecimal("25.0000"),
                " sar ", PaymentMethod.MADA, URI.create("https://ikal.example/payment-return"));
        ProviderPaymentIntentResult result = new ProviderPaymentIntentResult(
                " pay-1 ", " ref-1 ", URI.create("https://provider.example/checkout/1"));

        assertThat(request.currency()).isEqualTo("SAR");
        assertThat(result.providerPaymentId()).isEqualTo("pay-1");
        assertThat(result.checkoutUrl().getScheme()).isEqualTo("https");
        assertSensitiveFieldsAbsent(ProviderPaymentIntentRequest.class);
        assertSensitiveFieldsAbsent(ProviderPaymentIntentResult.class);
        assertThatThrownBy(() -> new ProviderPaymentIntentResult(
                "pay-1", null, URI.create("http://provider.example/checkout")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("checkoutUrl must be absolute HTTPS");
    }

    @Test
    void webhookTransportIsDefensiveAndRedacted() {
        byte[] source = "provider-event".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        ProviderWebhookRequest request = new ProviderWebhookRequest(
                source, Map.of("x-signature", "signature-value"));
        source[0] = 'X';
        byte[] returned = request.body();
        returned[0] = 'Y';

        assertThat(new String(request.body(), java.nio.charset.StandardCharsets.UTF_8))
                .isEqualTo("provider-event");
        assertThat(request.toString()).doesNotContain("provider-event", "signature-value")
                .contains("[REDACTED]");
    }

    @Test
    void refundResultAcceptsOnlyRefundStatuses() {
        ProviderRefundResult result = new ProviderRefundResult(
                "refund-1", PaymentStatus.PARTIALLY_REFUNDED,
                new BigDecimal("5.0000"), "SAR");

        assertThat(result.status()).isEqualTo(PaymentStatus.PARTIALLY_REFUNDED);
        assertThatThrownBy(() -> new ProviderRefundResult(
                "refund-2", PaymentStatus.CAPTURED, BigDecimal.ONE, "SAR"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("refund status is invalid");
    }

    private static void assertSensitiveFieldsAbsent(Class<?> type) {
        Set<String> names = Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName().toLowerCase(java.util.Locale.ROOT))
                .collect(Collectors.toSet());
        assertThat(names).noneMatch(name -> name.contains("cardnumber")
                || name.equals("pan") || name.contains("cvv") || name.contains("cvc")
                || name.contains("credential") || name.contains("secret")
                || name.contains("rawpayload"));
    }
}
