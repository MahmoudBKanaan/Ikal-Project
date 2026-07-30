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
class PaymentFailedStatusSupportTest {
    @Test
    void initiatedAndAuthorizedPaymentsCanFail() {
        Payment initiated = payment();
        Payment authorized = payment();
        authorized.markAuthorized();

        initiated.markFailed();
        authorized.markFailed();

        assertThat(initiated.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(authorized.getStatus()).isEqualTo(PaymentStatus.FAILED);
    }

    @Test
    void failedPaymentIsTerminalAndCannotChangeProviderReferences() {
        Payment payment = payment();
        payment.markFailed();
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
            assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        });
        assertThat(payment.getProviderPaymentId()).isEqualTo("pay-1");
    }

    @Test
    void databaseAllowsFailedStatus() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V121__create_payments.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("'CAPTURED','FAILED','CANCELLED'");
    }

    private static Payment payment() {
        return new Payment(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.CARD,
                new BigDecimal("10.0000"), "SAR", "Provider", "pay-1", null);
    }
}
