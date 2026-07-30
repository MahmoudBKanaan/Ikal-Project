package com.ikal.ops.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PaymentAmountTest {
    @Test
    void storesPositiveAmountAtTheSupportedMoneyBoundary() {
        BigDecimal maximum = new BigDecimal("999999999999999.9999");

        Payment payment = payment(maximum);

        assertThat(payment.getAmount()).isEqualByComparingTo(maximum);
    }

    @Test
    void rejectsMissingZeroNegativeOverScaleAndOverPrecisionAmounts() {
        assertInvalid(null);
        assertInvalid(BigDecimal.ZERO);
        assertInvalid(new BigDecimal("-0.0001"));
        assertInvalid(new BigDecimal("1.00001"));
        assertInvalid(new BigDecimal("1000000000000000.0000"));
    }

    @Test
    void mapsAmountAsRequiredImmutableNumericMoney() throws Exception {
        Column column = Payment.class.getDeclaredField("amount").getAnnotation(Column.class);

        assertThat(column.name()).isEqualTo("amount");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(column.precision()).isEqualTo(19);
        assertThat(column.scale()).isEqualTo(4);
        assertThat(Arrays.stream(Payment.class.getMethods()).map(method -> method.getName()))
                .doesNotContain("setAmount", "changeAmount", "updateAmount");
    }

    private static void assertInvalid(BigDecimal amount) {
        assertThatThrownBy(() -> payment(amount))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("amount is invalid");
    }

    private static Payment payment(BigDecimal amount) {
        return new Payment(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.CARD,
                amount, "SAR", "Provider", "pay-1", null);
    }
}
