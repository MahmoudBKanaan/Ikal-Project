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
class PaymentCancelledStatusSupportTest {
    @Test
    void initiatedAndAuthorizedPaymentsCanBeCancelled() {
        Payment initiated = payment();
        Payment authorized = payment();
        authorized.markAuthorized();

        initiated.cancel();
        authorized.cancel();

        assertThat(initiated.getStatus()).isEqualTo(PaymentStatus.CANCELLED);
        assertThat(authorized.getStatus()).isEqualTo(PaymentStatus.CANCELLED);
    }

    @Test
    void capturedPaymentCannotBeCancelled() {
        Payment payment = payment();
        payment.markAuthorized();
        payment.markCaptured();

        assertThatThrownBy(payment::cancel)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("payment cannot transition from CAPTURED");
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CAPTURED);
    }

    @Test
    void cancelledPaymentIsTerminalAndProviderReferencesRemainImmutable() {
        Payment payment = payment();
        payment.cancel();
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
            assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CANCELLED);
        });
        assertThat(payment.getProviderPaymentId()).isEqualTo("pay-1");
    }

    @Test
    void databaseAllowsCancelledStatus() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V121__create_payments.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("'FAILED','CANCELLED',")
                .contains("'REFUNDED','PARTIALLY_REFUNDED'");
    }

    private static Payment payment() {
        return new Payment(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.CARD,
                new BigDecimal("10.0000"), "SAR", "Provider", "pay-1", null);
    }
}
