package com.ikal.ops.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PaymentStatusTest {
    @Test
    void definesExactlyTheSkbPaymentStatuses() {
        assertThat(PaymentStatus.values()).containsExactly(
                PaymentStatus.INITIATED,
                PaymentStatus.AUTHORIZED,
                PaymentStatus.CAPTURED,
                PaymentStatus.FAILED,
                PaymentStatus.CANCELLED,
                PaymentStatus.REFUNDED,
                PaymentStatus.PARTIALLY_REFUNDED);
    }

    @Test
    void persistsStatusByStableEnumNameAndPreventsDirectMutation() throws Exception {
        Enumerated mapping = Payment.class.getDeclaredField("status")
                .getAnnotation(Enumerated.class);

        assertThat(mapping).isNotNull();
        assertThat(mapping.value()).isEqualTo(EnumType.STRING);
        assertThat(PaymentStatus.valueOf("PARTIALLY_REFUNDED"))
                .isEqualTo(PaymentStatus.PARTIALLY_REFUNDED);
        assertThat(Arrays.stream(Payment.class.getMethods()).map(method -> method.getName()))
                .doesNotContain("setStatus", "changeStatus");
    }

    @Test
    void databaseConstraintMatchesTheSkbStatusSet() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V121__create_payments.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains(
                "status IN ('INITIATED','AUTHORIZED','CAPTURED','FAILED','CANCELLED',");
        assertThat(migration).contains("'REFUNDED','PARTIALLY_REFUNDED')");
    }
}
