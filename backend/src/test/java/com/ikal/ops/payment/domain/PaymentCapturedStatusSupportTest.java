package com.ikal.ops.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PaymentCapturedStatusSupportTest {
    @Test
    void authorizedPaymentCanBecomeCaptured() {
        Payment payment = payment();
        payment.markAuthorized();

        payment.markCaptured();

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CAPTURED);
    }

    @Test
    void capturedPaymentCanBecomePartiallyOrFullyRefunded() {
        Payment partial = capturedPayment();
        Payment full = capturedPayment();

        partial.markPartiallyRefunded();
        full.markRefunded();

        assertThat(partial.getStatus()).isEqualTo(PaymentStatus.PARTIALLY_REFUNDED);
        assertThat(full.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
    }

    @Test
    void capturedPaymentRejectsFailureCancellationRecaptureAndReferenceMutation() {
        Payment payment = capturedPayment();

        assertThatThrownBy(payment::markFailed)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("payment cannot transition from CAPTURED");
        assertThatThrownBy(payment::cancel)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("payment cannot transition from CAPTURED");
        assertThatThrownBy(payment::markCaptured)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("payment must be AUTHORIZED but was CAPTURED");
        assertThatThrownBy(() -> payment.updateProviderReferences("changed", "changed"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("payment cannot transition from CAPTURED");
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CAPTURED);
        assertThat(payment.getProviderPaymentId()).isEqualTo("pay-1");
    }

    @Test
    void databaseAllowsCapturedStatus() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V121__create_payments.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("'INITIATED','AUTHORIZED','CAPTURED','FAILED'");
    }

    private static Payment capturedPayment() {
        Payment payment = payment();
        payment.markAuthorized();
        payment.markCaptured();
        return payment;
    }

    private static Payment payment() {
        return new Payment(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.CARD,
                new BigDecimal("10.0000"), "SAR", "Provider", "pay-1", null);
    }
}
