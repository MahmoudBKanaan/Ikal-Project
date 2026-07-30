package com.ikal.ops.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.validation.CardSecurityCodeDetection;
import com.ikal.ops.payment.integration.ProviderPaymentIntentResult;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class CvvStorageProhibitionTest {
    @Test
    void detectsCommonLabeledCardSecurityCodeFormats() {
        assertThat(CardSecurityCodeDetection.containsCardSecurityCode("cvv=123")).isTrue();
        assertThat(CardSecurityCodeDetection.containsCardSecurityCode("CVC2 1234")).isTrue();
        assertThat(CardSecurityCodeDetection.containsCardSecurityCode(
                "card-security-code: 987")).isTrue();
        assertThat(CardSecurityCodeDetection.containsCardSecurityCode(
                "card verification value 123")).isTrue();
    }

    @Test
    void rejectsCvvFromEveryPersistedPaymentMetadataField() {
        assertInvalid("CVV:123", "pay-1", null, "provider");
        assertInvalid("provider", "cvc=123", null, "providerPaymentId");
        assertInvalid("provider", "pay-1", "security_code 1234", "providerReference");
    }

    @Test
    void providerResponsesCannotCarryCvvAsOpaqueMetadata() {
        assertThatThrownBy(() -> new ProviderPaymentIntentResult(
                "pay-1", "CVC 123", URI.create("https://pay.example/checkout")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("providerReference is invalid");
    }

    @Test
    void shortNumericProviderReferencesRemainAllowedWhenNotLabeledAsCvv() {
        Payment payment = payment("provider", "pay-123", "reference-1234");

        assertThat(payment.getProviderReference()).isEqualTo("reference-1234");
    }

    @Test
    void paymentSchemaContainsNoCardSecurityCodeColumn() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V121__create_payments.sql"),
                StandardCharsets.UTF_8).toLowerCase();

        assertThat(migration).doesNotContain(
                " cvv ", " cvv,", " cvc ", " cvc,", "security_code", "card_verification");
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
