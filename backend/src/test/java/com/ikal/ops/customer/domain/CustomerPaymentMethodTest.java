package com.ikal.ops.customer.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.payment.domain.PaymentMethod;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class CustomerPaymentMethodTest {
    @Test
    void storesOnlyProviderReferenceAndDisplaySafeCardMetadata() {
        CustomerPaymentMethod method = method("pm_01JTEST", "4242");
        assertThat(method.getProviderPaymentMethodId()).isEqualTo("pm_01JTEST");
        assertThat(method.getLastFour()).isEqualTo("4242");
        assertThat(method.getMethod()).isEqualTo(PaymentMethod.MADA);
    }

    @Test
    void rejectsRawPanCvvAndUnsupportedPaymentRails() {
        assertThatThrownBy(() -> method("4111111111111111", "1111"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> method("cvv=123", "1111"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CustomerPaymentMethod(UUID.randomUUID(), UUID.randomUUID(),
                "MOYASAR", "pm_01JTEST", PaymentMethod.CASH,
                CustomerPaymentCardBrand.MADA, "4242", null, null, false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void requiresDisplaySafeLastFourAndPairedExpiry() {
        assertThatThrownBy(() -> method("pm_01JTEST", "42"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CustomerPaymentMethod(UUID.randomUUID(), UUID.randomUUID(),
                "MOYASAR", "pm_01JTEST", PaymentMethod.CARD,
                CustomerPaymentCardBrand.VISA, "4242", 8, null, false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void migrationEnforcesTokenUniquenessOneDefaultAndNoRawCardColumns() throws Exception {
        String sql = Files.readString(Path.of(
                "src/main/resources/db/migration/V160__create_customer_payment_methods.sql"));
        assertThat(sql)
                .contains("id UUID PRIMARY KEY DEFAULT uuid_generate_v4()")
                .contains("uq_customer_payment_methods_provider_token")
                .contains("uq_customer_payment_methods_one_default")
                .contains("WHERE default_method AND deleted_at IS NULL")
                .doesNotContain("card_number", "cvv", "security_code", "cardholder_name");
    }

    private CustomerPaymentMethod method(String providerId, String lastFour) {
        return new CustomerPaymentMethod(UUID.randomUUID(), UUID.randomUUID(), "MOYASAR",
                providerId, PaymentMethod.MADA, CustomerPaymentCardBrand.MADA,
                lastFour, 8, 2029, true);
    }
}
