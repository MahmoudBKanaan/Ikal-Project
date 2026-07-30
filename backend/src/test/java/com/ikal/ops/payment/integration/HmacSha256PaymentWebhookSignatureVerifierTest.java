package com.ikal.ops.payment.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class HmacSha256PaymentWebhookSignatureVerifierTest {
    @Mock private PaymentWebhookSigningSecretResolver secrets;

    @Test
    void acceptsValidSignatureWithNormalizedProviderAndClearsTransientSecret() throws Exception {
        byte[] secret = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        byte[] signingCopy = secret.clone();
        ProviderWebhookRequest request = request("verified-event");
        when(secrets.resolveSigningSecret("MOYASAR")).thenReturn(secret);
        String signature = "sha256=" + hmac(signingCopy, request.body());

        assertThatCode(() -> verifier().verify(" moyasar ", request, signature))
                .doesNotThrowAnyException();

        assertThat(secret).containsOnly((byte) 0);
        verify(secrets).resolveSigningSecret("MOYASAR");
    }

    @Test
    void rejectsAlteredBodyOrSignatureUsingFailClosedException() throws Exception {
        byte[] firstSecret = secret();
        ProviderWebhookRequest request = request("actual-event");
        when(secrets.resolveSigningSecret("MOYASAR")).thenReturn(firstSecret);
        String signatureForDifferentBody = hmac(secret(),
                "different-event".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> verifier().verify("MOYASAR", request,
                        signatureForDifferentBody))
                .isInstanceOf(SecurityException.class)
                .hasMessage("invalid webhook signature");
        assertThat(firstSecret).containsOnly((byte) 0);
    }

    @Test
    void rejectsMissingOrMalformedSignatureBeforeResolvingSecret() {
        ProviderWebhookRequest request = request("event");

        assertThatThrownBy(() -> verifier().verify("MOYASAR", request, null))
                .isInstanceOf(SecurityException.class)
                .hasMessage("webhook signature is required");
        assertThatThrownBy(() -> verifier().verify("MOYASAR", request, "not-a-signature"))
                .isInstanceOf(SecurityException.class)
                .hasMessage("webhook signature is invalid");
        verify(secrets, never()).resolveSigningSecret("MOYASAR");
    }

    @Test
    void rejectsWeakSigningSecretAndClearsIt() {
        byte[] weak = "too-short".getBytes(StandardCharsets.UTF_8);
        when(secrets.resolveSigningSecret("MOYASAR")).thenReturn(weak);

        assertThatThrownBy(() -> verifier().verify("MOYASAR", request("event"),
                        "0".repeat(64)))
                .isInstanceOf(SecurityException.class)
                .hasMessage("webhook signing secret is invalid");
        assertThat(weak).containsOnly((byte) 0);
    }

    @Test
    void acceptsRawUppercaseHexAndPrefixedSignatureEncodings() throws Exception {
        ProviderWebhookRequest request = request("event");
        byte[] firstSecret = secret();
        byte[] secondSecret = secret();
        String uppercase = hmac(secret(), request.body()).toUpperCase(java.util.Locale.ROOT);
        when(secrets.resolveSigningSecret("MOYASAR"))
                .thenReturn(firstSecret, secondSecret);

        assertThatCode(() -> verifier().verify("MOYASAR", request, uppercase))
                .doesNotThrowAnyException();
        assertThatCode(() -> verifier().verify(
                "MOYASAR", request, "  SHA256=" + uppercase + "  "))
                .doesNotThrowAnyException();
        assertThat(firstSecret).containsOnly((byte) 0);
        assertThat(secondSecret).containsOnly((byte) 0);
    }

    @Test
    void signsExactUtf8BodyBytesIncludingArabicAndLineBreaks() throws Exception {
        ProviderWebhookRequest request = request(
                "{\n\"message\":\"\u062f\u0641\u0639 \u0646\u0627\u062c\u062d\"\n}");
        byte[] resolvedSecret = secret();
        String signature = hmac(secret(), request.body());
        when(secrets.resolveSigningSecret("MOYASAR")).thenReturn(resolvedSecret);

        assertThatCode(() -> verifier().verify("MOYASAR", request, signature))
                .doesNotThrowAnyException();
        assertThat(resolvedSecret).containsOnly((byte) 0);
    }

    @Test
    void rejectsSingleNibbleSignatureTamperingAndClearsSecret() throws Exception {
        ProviderWebhookRequest request = request("event");
        byte[] resolvedSecret = secret();
        String valid = hmac(secret(), request.body());
        String tampered = (valid.charAt(0) == '0' ? "1" : "0") + valid.substring(1);
        when(secrets.resolveSigningSecret("MOYASAR")).thenReturn(resolvedSecret);

        assertThatThrownBy(() -> verifier().verify("MOYASAR", request, tampered))
                .isInstanceOf(SecurityException.class)
                .hasMessage("invalid webhook signature");
        assertThat(resolvedSecret).containsOnly((byte) 0);
    }

    @Test
    void rejectsInvalidProviderBeforeParsingSignatureOrResolvingSecret() {
        assertThatThrownBy(() -> verifier().verify(
                "../provider", request("event"), "0".repeat(64)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("providerCode is invalid");
        verify(secrets, never()).resolveSigningSecret(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void unavailableSigningSecretFailsClosed() {
        when(secrets.resolveSigningSecret("MOYASAR")).thenReturn(null);

        assertThatThrownBy(() -> verifier().verify(
                "MOYASAR", request("event"), "0".repeat(64)))
                .isInstanceOf(SecurityException.class)
                .hasMessage("webhook signing secret is unavailable");
    }

    private HmacSha256PaymentWebhookSignatureVerifier verifier() {
        return new HmacSha256PaymentWebhookSignatureVerifier(secrets);
    }

    private static ProviderWebhookRequest request(String body) {
        return new ProviderWebhookRequest(body.getBytes(StandardCharsets.UTF_8), Map.of());
    }

    private static byte[] secret() {
        return "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
    }

    private static String hmac(byte[] secret, byte[] body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(body));
    }
}
