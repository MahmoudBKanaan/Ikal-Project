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
class GoogleJwtIdentityVerifierTest {
    private static final Instant NOW = Instant.parse("2026-07-13T12:00:00Z");
    @Mock private JwtDecoder decoder;

    @Test
    void acceptsSignedTokenWithGoogleIssuerAudienceAndVerifiedEmail() {
        when(decoder.decode("signed-token")).thenReturn(jwt(
                "https://accounts.google.com", List.of("ikal-google-client"), true, NOW.plusSeconds(300)));
        GoogleJwtIdentityVerifier verifier = new GoogleJwtIdentityVerifier(
                decoder, "ikal-google-client", Clock.fixed(NOW, ZoneOffset.UTC));

        assertThat(verifier.verify("signed-token"))
                .isEqualTo(new GoogleIdentity("google-subject", "user@example.com"));
    }

    @Test
    void rejectsWrongAudienceUnverifiedEmailAndExpiredTokenUniformly() {
        GoogleJwtIdentityVerifier verifier = new GoogleJwtIdentityVerifier(
                decoder, "ikal-google-client", Clock.fixed(NOW, ZoneOffset.UTC));
        when(decoder.decode("wrong-audience")).thenReturn(jwt(
                "https://accounts.google.com", List.of("other-client"), true, NOW.plusSeconds(300)));
        when(decoder.decode("unverified")).thenReturn(jwt(
                "https://accounts.google.com", List.of("ikal-google-client"), false, NOW.plusSeconds(300)));
        when(decoder.decode("expired")).thenReturn(jwt(
                "https://accounts.google.com", List.of("ikal-google-client"), true, NOW));

        for (String token : List.of("wrong-audience", "unverified", "expired")) {
            assertThatThrownBy(() -> verifier.verify(token))
                    .isInstanceOf(BadCredentialsException.class)
                    .hasMessage("Authentication failed");
        }
    }

    @Test
    void rejectsRequestsWhenGoogleClientIdIsNotConfigured() {
        GoogleJwtIdentityVerifier verifier = new GoogleJwtIdentityVerifier(
                decoder, " ", Clock.fixed(NOW, ZoneOffset.UTC));
        assertThatThrownBy(() -> verifier.verify("signed-token"))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void rejectsWrongIssuerAndMissingSubjectWithSameSafeFailure() {
        GoogleJwtIdentityVerifier verifier = new GoogleJwtIdentityVerifier(
                decoder, "ikal-google-client", Clock.fixed(NOW, ZoneOffset.UTC));
        when(decoder.decode("wrong-issuer")).thenReturn(jwt(
                "https://attacker.example", List.of("ikal-google-client"), true, NOW.plusSeconds(300)));
        Jwt missingSubject = Jwt.withTokenValue("redacted")
                .header("alg", "RS256")
                .issuer("https://accounts.google.com")
                .audience(List.of("ikal-google-client"))
                .issuedAt(NOW.minusSeconds(10))
                .expiresAt(NOW.plusSeconds(300))
                .claim("email", "user@example.com")
                .claim("email_verified", true)
                .build();
        when(decoder.decode("missing-subject")).thenReturn(missingSubject);

        for (String token : List.of("wrong-issuer", "missing-subject")) {
            assertThatThrownBy(() -> verifier.verify(token))
                    .isInstanceOf(BadCredentialsException.class)
                    .hasMessage("Authentication failed");
        }
    }

    private static Jwt jwt(String issuer, List<String> audience, boolean verified, Instant expiresAt) {
        return Jwt.withTokenValue("redacted")
                .header("alg", "RS256")
                .subject("google-subject")
                .issuer(issuer)
                .audience(audience)
                .issuedAt(NOW.minusSeconds(10))
                .expiresAt(expiresAt)
                .claim("email", "USER@Example.COM")
                .claim("email_verified", verified)
                .build();
    }
}
