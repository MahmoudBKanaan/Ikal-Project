package com.ikal.ops.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PaymentProviderPaymentIdTest {
    @Test
    void trimsAndStoresOpaqueProviderPaymentIdentifier() {
        Payment payment = payment("  pay_01J2ABC-xyz  ");

        assertThat(payment.getProviderPaymentId()).isEqualTo("pay_01J2ABC-xyz");
    }

    @Test
    void permitsIdentifierAssignmentOnlyBeforePaymentIsCaptured() {
        Payment payment = payment(null);

        payment.updateProviderReferences(" pay_authorized ", " ref-1 ");
        assertThat(payment.getProviderPaymentId()).isEqualTo("pay_authorized");
        payment.markAuthorized();
        payment.updateProviderReferences("pay_final", "ref-2");
        payment.markCaptured();

        assertThatThrownBy(() -> payment.updateProviderReferences("pay_changed", "ref-3"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("payment cannot transition from CAPTURED");
        assertThat(payment.getProviderPaymentId()).isEqualTo("pay_final");
    }

    @Test
    void treatsBlankAsAbsentAndRejectsInvalidIdentifierText() {
        assertThat(payment(null).getProviderPaymentId()).isNull();
        assertThat(payment("   ").getProviderPaymentId()).isNull();
        assertInvalid("p".repeat(256));
        assertInvalid("pay-id\u0000hidden");
        assertInvalid("<script>pay-id</script>");
    }

    @Test
    void mapsIdentifierAndEnforcesProviderScopedUniqueness() throws Exception {
        Column column = Payment.class.getDeclaredField("providerPaymentId")
                .getAnnotation(Column.class);
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V121__create_payments.sql"),
                StandardCharsets.UTF_8);

        assertThat(column.name()).isEqualTo("provider_payment_id");
        assertThat(column.nullable()).isTrue();
        assertThat(column.length()).isEqualTo(255);
        assertThat(migration)
                .contains("provider_payment_id VARCHAR(255)")
                .contains("UNIQUE (provider, provider_payment_id)")
                .contains("provider_payment_id IS NULL OR btrim(provider_payment_id) <> ''");
    }

    private static void assertInvalid(String providerPaymentId) {
        assertThatThrownBy(() -> payment(providerPaymentId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("providerPaymentId is invalid");
    }

    private static Payment payment(String providerPaymentId) {
        return new Payment(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.CARD,
                new BigDecimal("10.0000"), "SAR", "Provider",
                providerPaymentId, null);
    }
}
