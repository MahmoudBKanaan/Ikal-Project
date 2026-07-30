package com.ikal.ops.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.validation.RawCardNumberDetection;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class RawCardNumberStorageProhibitionTest {
    @Test
    void detectsContiguousSpacedAndHyphenatedRawCardNumbers() {
        assertThat(RawCardNumberDetection.containsRawCardNumber("4111111111111111")).isTrue();
        assertThat(RawCardNumberDetection.containsRawCardNumber("5555 5555 5555 4444")).isTrue();
        assertThat(RawCardNumberDetection.containsRawCardNumber("4012-8888-8888-1881")).isTrue();
    }

    @Test
    void rejectsRawCardNumberInEveryPersistedProviderMetadataField() {
        assertInvalid("4111111111111111", "pay-1", null, "provider");
        assertInvalid("provider", "5555 5555 5555 4444", null, "providerPaymentId");
        assertInvalid("provider", "pay-1", "4012-8888-8888-1881", "providerReference");
    }

    @Test
    void rejectsRawCardNumberWhenProviderReferencesAreUpdated() {
        Payment payment = payment("provider", "pay-1", "reference-1");

        assertThatThrownBy(() -> payment.updateProviderReferences(
                "pay-2", "card 4111-1111-1111-1111"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("providerReference is invalid");
        assertThat(payment.getProviderPaymentId()).isEqualTo("pay-1");
        assertThat(payment.getProviderReference()).isEqualTo("reference-1");
    }

    @Test
    void permitsOpaqueIdentifiersThatAreNotPlausibleCardNumbers() {
        Payment payment = payment("MOYASAR", "pay_202607140001", "order-2026-0001");

        assertThat(payment.getProviderPaymentId()).isEqualTo("pay_202607140001");
        assertThat(payment.getProviderReference()).isEqualTo("order-2026-0001");
    }

    private static void assertInvalid(String provider, String providerPaymentId,
            String providerReference, String field) {
        assertThatThrownBy(() -> payment(provider, providerPaymentId, providerReference))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(field + " is invalid");
    }

    private static Payment payment(String provider, String providerPaymentId,
            String providerReference) {
        return new Payment(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.CARD,
                new BigDecimal("10.0000"), "SAR", provider,
                providerPaymentId, providerReference);
    }
}
