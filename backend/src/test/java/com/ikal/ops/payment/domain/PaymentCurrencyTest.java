package com.ikal.ops.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PaymentCurrencyTest {
    @Test
    void normalizesAndStoresIsoCurrencyCode() {
        assertThat(payment(" sar ").getCurrency()).isEqualTo("SAR");
        assertThat(payment("usd").getCurrency()).isEqualTo("USD");
    }

    @Test
    void rejectsMissingBlankAndUnknownCurrencyCodes() {
        assertThatThrownBy(() -> payment(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("currency is required");
        for (String value : new String[]{"", "   ", "SR", "SARR", "123", "ZZZ"}) {
            assertThatThrownBy(() -> payment(value))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("currency is invalid");
        }
    }

    @Test
    void mapsCurrencyAsRequiredImmutableThreeCharacterValue() throws Exception {
        Column column = Payment.class.getDeclaredField("currency").getAnnotation(Column.class);
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V121__create_payments.sql"),
                StandardCharsets.UTF_8);

        assertThat(column.name()).isEqualTo("currency");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(column.length()).isEqualTo(3);
        assertThat(migration).contains("currency VARCHAR(3) NOT NULL")
                .contains("ck_payments_currency CHECK (currency ~ '^[A-Z]{3}$')");
        assertThat(Arrays.stream(Payment.class.getMethods()).map(method -> method.getName()))
                .doesNotContain("setCurrency", "changeCurrency", "updateCurrency");
    }

    private static Payment payment(String currency) {
        return new Payment(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.CARD,
                new BigDecimal("10.0000"), currency, "Provider", "pay-1", null);
    }
}
