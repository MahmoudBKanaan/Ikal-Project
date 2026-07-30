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
class PaymentProviderTest {
    @Test
    void trimsAndStoresProviderNameWithoutChangingItsCase() {
        assertThat(payment("  Moyasar  ").getProvider()).isEqualTo("Moyasar");
        assertThat(payment("HyperPay").getProvider()).isEqualTo("HyperPay");
    }

    @Test
    void allowsProviderToBeAbsentForNonProviderPaymentMethods() {
        assertThat(payment(null).getProvider()).isNull();
        assertThat(payment("   ").getProvider()).isNull();
    }

    @Test
    void validatesProviderLengthAndRejectsUnsafeText() {
        assertThat(payment("مقدم دفع".repeat(10)).getProvider()).isNotBlank();
        assertInvalid("p".repeat(101));
        assertInvalid("Provider\u0000Name");
        assertInvalid("<script>alert(1)</script>");
        assertInvalid("javascript:alert(1)");
    }

    @Test
    void mapsProviderAsOptionalImmutableMetadata() throws Exception {
        Column column = Payment.class.getDeclaredField("provider").getAnnotation(Column.class);

        assertThat(column.name()).isEqualTo("provider");
        assertThat(column.nullable()).isTrue();
        assertThat(column.updatable()).isFalse();
        assertThat(column.length()).isEqualTo(100);
        assertThat(Arrays.stream(Payment.class.getMethods()).map(method -> method.getName()))
                .doesNotContain("setProvider", "changeProvider", "updateProvider");
    }

    private static void assertInvalid(String provider) {
        assertThatThrownBy(() -> payment(provider))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("provider is invalid");
    }

    private static Payment payment(String provider) {
        return new Payment(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.CARD,
                new BigDecimal("10.0000"), "SAR", provider, "pay-1", null);
    }
}
