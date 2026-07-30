package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

@ExtendWith(MockitoExtension.class)
class AppleJwtIdentityVerifierTest {
    private static final Instant NOW = Instant.parse("2026-07-13T13:00:00Z");
    @Mock private JwtDecoder decoder;

    @Test
    void acceptsAppleTokenForConfiguredMobileAudienceAndMatchingNonce() {
        when(decoder.decode("signed-token")).thenReturn(jwt(
                AppleJwtIdentityVerifier.APPLE_ISSUER, List.of("com.ikal.mobile"), "mobile-nonce", NOW.plusSeconds(300)));
        AppleJwtIdentityVerifier verifier = new AppleJwtIdentityVerifier(
                decoder, "com.ikal.mobile,com.ikal.mobile.dev", Clock.fixed(NOW, ZoneOffset.UTC));

        assertThat(verifier.verify("signed-token", "mobile-nonce"))
                .isEqualTo(new AppleIdentity("apple-subject", "user@privaterelay.appleid.com"));
    }

    @Test
    void rejectsWrongIssuerAudienceNonceAndExpiredTokenUniformly() {
        AppleJwtIdentityVerifier verifier = new AppleJwtIdentityVerifier(
                decoder, "com.ikal.mobile", Clock.fixed(NOW, ZoneOffset.UTC));
        when(decoder.decode("issuer")).thenReturn(jwt(
                "https://attacker.example", List.of("com.ikal.mobile"), "nonce", NOW.plusSeconds(300)));
        when(decoder.decode("audience")).thenReturn(jwt(
                AppleJwtIdentityVerifier.APPLE_ISSUER, List.of("other.app"), "nonce", NOW.plusSeconds(300)));
        when(decoder.decode("nonce")).thenReturn(jwt(
                AppleJwtIdentityVerifier.APPLE_ISSUER, List.of("com.ikal.mobile"), "other", NOW.plusSeconds(300)));
        when(decoder.decode("expired")).thenReturn(jwt(
                AppleJwtIdentityVerifier.APPLE_ISSUER, List.of("com.ikal.mobile"), "nonce", NOW));

        for (String token : List.of("issuer", "audience", "nonce", "expired")) {
            assertThatThrownBy(() -> verifier.verify(token, "nonce"))
                    .isInstanceOf(BadCredentialsException.class)
                    .hasMessage("Authentication failed");
        }
    }

    @Test
    void acceptsAppleTokenWhenEmailIsAbsentAfterInitialAuthorization() {
        Jwt token = Jwt.withTokenValue("redacted")
                .header("alg", "RS256").subject("apple-subject")
                .issuer(AppleJwtIdentityVerifier.APPLE_ISSUER)
                .audience(List.of("com.ikal.mobile"))
                .issuedAt(NOW.minusSeconds(10)).expiresAt(NOW.plusSeconds(300))
                .claim("nonce", "nonce").build();
        when(decoder.decode("without-email")).thenReturn(token);
        AppleJwtIdentityVerifier verifier = new AppleJwtIdentityVerifier(
                decoder, "com.ikal.mobile", Clock.fixed(NOW, ZoneOffset.UTC));

        assertThat(verifier.verify("without-email", "nonce").email()).isNull();
    }

    @Test
    void rejectsMissingSubjectAndMissingClientConfigurationUniformly() {
        Jwt missingSubject = Jwt.withTokenValue("redacted")
                .header("alg", "RS256")
                .issuer(AppleJwtIdentityVerifier.APPLE_ISSUER)
                .audience(List.of("com.ikal.mobile"))
                .issuedAt(NOW.minusSeconds(10))
                .expiresAt(NOW.plusSeconds(300))
                .claim("nonce", "nonce")
                .build();
        when(decoder.decode("missing-subject")).thenReturn(missingSubject);
        AppleJwtIdentityVerifier configured = new AppleJwtIdentityVerifier(
                decoder, "com.ikal.mobile", Clock.fixed(NOW, ZoneOffset.UTC));
        AppleJwtIdentityVerifier unconfigured = new AppleJwtIdentityVerifier(
                decoder, " ", Clock.fixed(NOW, ZoneOffset.UTC));

        assertThatThrownBy(() -> configured.verify("missing-subject", "nonce"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");
        assertThatThrownBy(() -> unconfigured.verify("signed-token", "nonce"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Authentication failed");
    }

    private static Jwt jwt(String issuer, List<String> audience, String nonce, Instant expiresAt) {
        return Jwt.withTokenValue("redacted")
                .header("alg", "RS256").subject("apple-subject").issuer(issuer).audience(audience)
                .issuedAt(NOW.minusSeconds(10)).expiresAt(expiresAt)
                .claim("nonce", nonce).claim("email", "USER@privaterelay.appleid.com").build();
    }
}
