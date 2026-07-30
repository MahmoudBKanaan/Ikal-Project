package com.ikal.ops.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PaymentTest {
    @Test
    void createsInitiatedTenantScopedPaymentWithNormalizedMetadata() {
        UUID companyId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        Payment payment = new Payment(companyId, orderId, PaymentMethod.MADA,
                new BigDecimal("42.5000"), " sar ", "  Moyasar  ",
                " pay_123 ", " order-ref-1 ");

        assertThat(payment.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(payment.getOrderId()).isEqualTo(orderId);
        assertThat(payment.getMethod()).isEqualTo(PaymentMethod.MADA);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.INITIATED);
        assertThat(payment.getAmount()).isEqualByComparingTo("42.5000");
        assertThat(payment.getCurrency()).isEqualTo("SAR");
        assertThat(payment.getProvider()).isEqualTo("Moyasar");
        assertThat(payment.getProviderPaymentId()).isEqualTo("pay_123");
        assertThat(payment.getProviderReference()).isEqualTo("order-ref-1");
    }

    @Test
    void supportsControlledAuthorizationCaptureAndRefundLifecycle() {
        Payment payment = payment();

        payment.markAuthorized();
        payment.markCaptured();
        payment.markPartiallyRefunded();
        payment.markRefunded();

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThatThrownBy(payment::markCaptured)
                .isInstanceOf(IllegalStateException.class);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
    }

    @Test
    void validatesMoneyCurrencyAndSafeProviderMetadata() {
        assertThatThrownBy(() -> new Payment(UUID.randomUUID(), UUID.randomUUID(),
                PaymentMethod.CARD, BigDecimal.ZERO, "SAR", null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("amount is invalid");
        assertThatThrownBy(() -> new Payment(UUID.randomUUID(), UUID.randomUUID(),
                PaymentMethod.CARD, BigDecimal.ONE, "INVALID", null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("currency is invalid");
        assertThatThrownBy(() -> new Payment(UUID.randomUUID(), UUID.randomUUID(),
                PaymentMethod.CARD, BigDecimal.ONE, "SAR", "<script>x</script>", null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("provider is invalid");
    }

    @Test
    void mapsSkbFieldsAndSchemaWithoutSensitiveCardColumns() throws Exception {
        Column amount = Payment.class.getDeclaredField("amount").getAnnotation(Column.class);
        Enumerated status = Payment.class.getDeclaredField("status").getAnnotation(Enumerated.class);
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V121__create_payments.sql"),
                StandardCharsets.UTF_8);

        assertThat(amount.precision()).isEqualTo(19);
        assertThat(amount.scale()).isEqualTo(4);
        assertThat(status.value()).isEqualTo(EnumType.STRING);
        assertThat(Arrays.stream(Payment.class.getDeclaredFields()).map(field -> field.getName()))
                .contains("orderId", "method", "status", "amount", "currency", "provider",
                        "providerPaymentId", "providerReference")
                .doesNotContain("cardNumber", "pan", "cvv", "cvc", "rawPayload", "secret");
        assertThat(migration.toLowerCase())
                .doesNotContain("card_number", " pan ", "cvv", "cvc", "raw_payload",
                        "credential_secret", "access_token");
    }

    private static Payment payment() {
        return new Payment(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.CARD,
                new BigDecimal("10.0000"), "SAR", "Provider", "pay-1", null);
    }
}
