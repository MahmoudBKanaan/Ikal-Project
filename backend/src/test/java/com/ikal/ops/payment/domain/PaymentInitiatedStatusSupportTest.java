package com.ikal.ops.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PaymentInitiatedStatusSupportTest {
    @Test
    void everyNewPaymentStartsAsInitiatedWithoutClientStatusInput() {
        Payment payment = payment();

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.INITIATED);
        assertThat(Arrays.stream(Payment.class.getConstructors())
                .flatMap(constructor -> Arrays.stream(constructor.getParameterTypes())))
                .doesNotContain(PaymentStatus.class);
    }

    @Test
    void initiatedPaymentCanBeAuthorizedFailedOrCancelled() {
        Payment authorized = payment();
        Payment failed = payment();
        Payment cancelled = payment();

        authorized.markAuthorized();
        failed.markFailed();
        cancelled.cancel();

        assertThat(authorized.getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);
        assertThat(failed.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(cancelled.getStatus()).isEqualTo(PaymentStatus.CANCELLED);
    }

    @Test
    void initiatedPaymentCannotSkipAuthorizationOrRefundStages() {
        Payment payment = payment();

        assertThatThrownBy(payment::markCaptured)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("payment must be AUTHORIZED but was INITIATED");
        assertThatThrownBy(payment::markPartiallyRefunded)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("payment must be CAPTURED but was INITIATED");
        assertThatThrownBy(payment::markRefunded)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("payment cannot transition from INITIATED");
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.INITIATED);
    }

    @Test
    void databaseAllowsInitiatedStatus() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V121__create_payments.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("status IN ('INITIATED','AUTHORIZED','CAPTURED'");
    }

    private static Payment payment() {
        return new Payment(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.CARD,
                new BigDecimal("10.0000"), "SAR", "Provider", "pay-1", null);
    }
}
