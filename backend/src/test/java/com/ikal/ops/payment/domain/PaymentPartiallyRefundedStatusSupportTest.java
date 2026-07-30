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
class PaymentPartiallyRefundedStatusSupportTest {
    @Test
    void capturedPaymentCanBecomePartiallyRefunded() {
        Payment payment = capturedPayment();

        payment.markPartiallyRefunded();

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PARTIALLY_REFUNDED);
    }

    @Test
    void partiallyRefundedPaymentCanProgressToFullRefund() {
        Payment payment = capturedPayment();
        payment.markPartiallyRefunded();

        payment.markRefunded();

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
    }

    @Test
    void paymentCannotBecomePartiallyRefundedBeforeCapture() {
        Payment initiated = payment();
        Payment authorized = payment();
        authorized.markAuthorized();

        assertThatThrownBy(initiated::markPartiallyRefunded)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("payment must be CAPTURED but was INITIATED");
        assertThatThrownBy(authorized::markPartiallyRefunded)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("payment must be CAPTURED but was AUTHORIZED");
        assertThat(initiated.getStatus()).isEqualTo(PaymentStatus.INITIATED);
        assertThat(authorized.getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);
    }

    @Test
    void partialRefundCannotRepeatOrMutateProviderReferences() {
        Payment payment = capturedPayment();
        payment.markPartiallyRefunded();

        assertThatThrownBy(payment::markPartiallyRefunded)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("payment must be CAPTURED but was PARTIALLY_REFUNDED");
        assertThatThrownBy(() -> payment.updateProviderReferences("changed", "changed"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("payment cannot transition from PARTIALLY_REFUNDED");
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PARTIALLY_REFUNDED);
        assertThat(payment.getProviderPaymentId()).isEqualTo("pay-1");
    }

    @Test
    void databaseAllowsPartiallyRefundedStatus() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V121__create_payments.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("'REFUNDED','PARTIALLY_REFUNDED'");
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
