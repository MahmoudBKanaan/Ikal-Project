package com.ikal.ops.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.validation.SensitivePaymentDataDetection;
import com.ikal.ops.payment.integration.ProviderPaymentIntentResult;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class SensitivePaymentDataStorageProhibitionTest {
    @Test
    void detectsPaymentTokensTrackDataPinBlocksCryptogramsAndExpiryData() {
        assertSensitive("paymentToken=tok_private");
        assertSensitive("trackData: B4111111111111111^NAME");
        assertSensitive("PIN block 9A81FF");
        assertSensitive("cryptogram=secret-value");
        assertSensitive("card_expiry=12/30");
        assertSensitive("cardholder authentication value auth-secret");
    }

    @Test
    void rejectsSensitiveDataFromEveryPersistedPaymentMetadataField() {
        assertInvalid("cardToken=tok_private", "pay-1", null, "provider");
        assertInvalid("provider", "track_1=secret", null, "providerPaymentId");
        assertInvalid("provider", "pay-1", "cryptogram: private", "providerReference");
    }

    @Test
    void providerResponseMetadataCannotCarryPaymentSecrets() {
        assertThatThrownBy(() -> new ProviderPaymentIntentResult(
                "pay-1", "pin_block=private", URI.create("https://pay.example/checkout")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("providerReference is invalid");
    }

    @Test
    void safeOpaqueProviderMetadataRemainsSupported() {
        Payment payment = payment("MOYASAR", "pay_01J2ABC", "merchant-order-42");

        assertThat(payment.getProviderPaymentId()).isEqualTo("pay_01J2ABC");
        assertThat(payment.getProviderReference()).isEqualTo("merchant-order-42");
    }

    @Test
    void entityAndSchemaExposeNoSensitivePaymentStorageFields() throws Exception {
        String sqlWithoutComments = Files.readString(Path.of(
                        "src/main/resources/db/migration/V121__create_payments.sql"),
                        StandardCharsets.UTF_8)
                .replaceAll("(?m)^--.*$", "")
                .toLowerCase(Locale.ROOT);
        String fields = Arrays.toString(Arrays.stream(Payment.class.getDeclaredFields())
                .map(field -> field.getName().toLowerCase(Locale.ROOT)).toArray());

        assertThat(fields).doesNotContain(
                "token", "track", "pin", "cryptogram", "expiry", "expiration", "cardholder");
        assertThat(sqlWithoutComments).doesNotContain(
                "payment_token", "card_token", "track_data", "pin_block", "cryptogram",
                "card_expiry", "cardholder_name");
    }

    private static void assertSensitive(String value) {
        assertThat(SensitivePaymentDataDetection.containsSensitivePaymentData(value)).isTrue();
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
