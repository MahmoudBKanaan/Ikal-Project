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
class PaymentProviderReferenceTest {
    @Test
    void trimsAndStoresProviderCorrelationReference() {
        assertThat(payment("  merchant-order-2026-001  ").getProviderReference())
                .isEqualTo("merchant-order-2026-001");
    }

    @Test
    void permitsReferenceUpdatesOnlyDuringProviderSetupAndAuthorization() {
        Payment payment = payment(null);

        payment.updateProviderReferences("pay-1", " reference-1 ");
        payment.markAuthorized();
        payment.updateProviderReferences("pay-1", "reference-2");
        payment.markCaptured();

        assertThat(payment.getProviderReference()).isEqualTo("reference-2");
        assertThatThrownBy(() -> payment.updateProviderReferences("pay-1", "reference-3"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("payment cannot transition from CAPTURED");
        assertThat(payment.getProviderReference()).isEqualTo("reference-2");
    }

    @Test
    void treatsBlankAsAbsentAndRejectsUnsafeReferenceText() {
        assertThat(payment(null).getProviderReference()).isNull();
        assertThat(payment("   ").getProviderReference()).isNull();
        assertInvalid("r".repeat(256));
        assertInvalid("reference\u0000hidden");
        assertInvalid("<img src=x onerror=alert(1)>");
        assertInvalid("javascript:alert(1)");
    }

    @Test
    void mapsReferenceAsOptionalProviderMetadataWithoutRawPayloadStorage() throws Exception {
        Column column = Payment.class.getDeclaredField("providerReference")
                .getAnnotation(Column.class);
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V121__create_payments.sql"),
                StandardCharsets.UTF_8);

        assertThat(column.name()).isEqualTo("provider_reference");
        assertThat(column.nullable()).isTrue();
        assertThat(column.length()).isEqualTo(255);
        assertThat(migration)
                .contains("provider_reference VARCHAR(255)")
                .contains("provider_reference IS NULL OR btrim(provider_reference) <> ''")
                .doesNotContain("provider_raw_payload", "provider_credentials");
    }

    private static void assertInvalid(String providerReference) {
        assertThatThrownBy(() -> payment(providerReference))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("providerReference is invalid");
    }

    private static Payment payment(String providerReference) {
        return new Payment(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.CARD,
                new BigDecimal("10.0000"), "SAR", "Provider", "pay-1",
                providerReference);
    }
}
