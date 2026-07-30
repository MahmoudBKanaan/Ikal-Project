package com.ikal.ops.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PaymentMethodTest {
    @Test
    void definesSupportedServerSelectedPaymentRails() {
        assertThat(PaymentMethod.values()).containsExactly(
                PaymentMethod.CASH,
                PaymentMethod.CARD,
                PaymentMethod.MADA,
                PaymentMethod.APPLE_PAY,
                PaymentMethod.STC_PAY,
                PaymentMethod.BANK_TRANSFER,
                PaymentMethod.PLATFORM);
    }

    @Test
    void persistsPaymentMethodByStableEnumName() throws Exception {
        Enumerated mapping = Payment.class.getDeclaredField("method")
                .getAnnotation(Enumerated.class);

        assertThat(mapping).isNotNull();
        assertThat(mapping.value()).isEqualTo(EnumType.STRING);
        assertThat(PaymentMethod.valueOf("MADA")).isEqualTo(PaymentMethod.MADA);
        assertThat(PaymentMethod.APPLE_PAY.name()).isEqualTo("APPLE_PAY");
    }

    @Test
    void databaseConstraintMatchesEnumAndContainsNoSensitivePaymentData() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V121__create_payments.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains(
                "method IN ('CASH','CARD','MADA','APPLE_PAY','STC_PAY','BANK_TRANSFER','PLATFORM')");
        assertThat(java.util.Arrays.stream(PaymentMethod.class.getDeclaredFields())
                .map(field -> field.getName()))
                .doesNotContain("cardNumber", "cvv", "token", "providerSecret");
    }
}
