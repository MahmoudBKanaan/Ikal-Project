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
class PaymentAuthorizedStatusSupportTest {
    @Test
    void initiatedPaymentCanBecomeAuthorized() {
        Payment payment = payment();

        payment.markAuthorized();

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);
    }

    @Test
    void authorizedPaymentCanBeCapturedFailedOrCancelled() {
        Payment captured = authorizedPayment();
        Payment failed = authorizedPayment();
        Payment cancelled = authorizedPayment();

        captured.markCaptured();
        failed.markFailed();
        cancelled.cancel();

        assertThat(captured.getStatus()).isEqualTo(PaymentStatus.CAPTURED);
        assertThat(failed.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(cancelled.getStatus()).isEqualTo(PaymentStatus.CANCELLED);
    }

    @Test
    void authorizedPaymentCanReceiveFinalProviderReferencesBeforeCapture() {
        Payment payment = authorizedPayment();

        payment.updateProviderReferences(" pay-authorized ", " provider-reference ");

        assertThat(payment.getProviderPaymentId()).isEqualTo("pay-authorized");
        assertThat(payment.getProviderReference()).isEqualTo("provider-reference");
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);
    }

    @Test
    void authorizedPaymentRejectsRepeatedAuthorizationAndPrematureRefunds() {
        Payment payment = authorizedPayment();

        assertThatThrownBy(payment::markAuthorized)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("payment must be INITIATED but was AUTHORIZED");
        assertThatThrownBy(payment::markPartiallyRefunded)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("payment must be CAPTURED but was AUTHORIZED");
        assertThatThrownBy(payment::markRefunded)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("payment cannot transition from AUTHORIZED");
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);
    }

    @Test
    void databaseAllowsAuthorizedStatus() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V121__create_payments.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("'INITIATED','AUTHORIZED','CAPTURED'");
    }

    private static Payment authorizedPayment() {
        Payment payment = payment();
        payment.markAuthorized();
        return payment;
    }

    private static Payment payment() {
        return new Payment(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.CARD,
                new BigDecimal("10.0000"), "SAR", "Provider", "pay-1", null);
    }
}
