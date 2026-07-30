package com.ikal.ops.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PaymentRefundedStatusSupportTest {
    @Test
    void capturedPaymentCanBeFullyRefundedDirectly() {
        Payment payment = capturedPayment();

        payment.markRefunded();

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
    }

    @Test
    void partiallyRefundedPaymentCanBecomeFullyRefunded() {
        Payment payment = capturedPayment();
        payment.markPartiallyRefunded();

        payment.markRefunded();

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
    }

    @Test
    void refundedPaymentIsTerminalAndProviderReferencesRemainImmutable() {
        Payment payment = capturedPayment();
        payment.markRefunded();
        List<Runnable> invalidCommands = List.of(
                payment::markAuthorized,
                payment::markCaptured,
                payment::markFailed,
                payment::cancel,
                payment::markPartiallyRefunded,
                payment::markRefunded,
                () -> payment.updateProviderReferences("changed", "changed"));

        invalidCommands.forEach(command -> {
            assertThatThrownBy(command::run).isInstanceOf(IllegalStateException.class);
            assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        });
        assertThat(payment.getProviderPaymentId()).isEqualTo("pay-1");
    }

    @Test
    void databaseAllowsRefundedStatus() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V121__create_payments.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("'REFUNDED','PARTIALLY_REFUNDED'");
    }

    private static Payment capturedPayment() {
        Payment payment = new Payment(UUID.randomUUID(), UUID.randomUUID(),
                PaymentMethod.CARD, new BigDecimal("10.0000"), "SAR",
                "Provider", "pay-1", null);
        payment.markAuthorized();
        payment.markCaptured();
        return payment;
    }
}
