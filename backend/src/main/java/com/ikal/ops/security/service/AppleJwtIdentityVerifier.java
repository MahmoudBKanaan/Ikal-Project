package com.ikal.ops.security.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** Verifies Sign in with Apple identity tokens for configured mobile application audiences. */
@Service
public class AppleJwtIdentityVerifier implements AppleIdentityVerifier {

    static final String APPLE_JWK_SET_URI = "https://appleid.apple.com/auth/keys";
    static final String APPLE_ISSUER = "https://appleid.apple.com";
    private static final String AUTHENTICATION_FAILED = "Authentication failed";

    private final JwtDecoder decoder;
    private final List<String> clientIds;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public AppleJwtIdentityVerifier(@Value("${ikal.auth.apple.client-ids:}") String clientIds) {
        NimbusJwtDecoder jwtDecoder = NimbusJwtDecoder.withJwkSetUri(APPLE_JWK_SET_URI).build();
        jwtDecoder.setJwtValidator(JwtValidators.createDefault());
        this.decoder = jwtDecoder;
        this.clientIds = parseClientIds(clientIds);
        this.clock = Clock.systemUTC();
    }

    AppleJwtIdentityVerifier(JwtDecoder decoder, String clientIds, Clock clock) {
        this.decoder = Objects.requireNonNull(decoder, "decoder is required");
        this.clientIds = parseClientIds(clientIds);
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Override
    public AppleIdentity verify(String rawIdToken, String expectedNonce) {
        if (!StringUtils.hasText(rawIdToken) || !StringUtils.hasText(expectedNonce) || clientIds.isEmpty()) {
            throw failure();
        }
        try {
            Jwt jwt = decoder.decode(rawIdToken);
            String subject = jwt.getSubject();
            String nonce = jwt.getClaimAsString("nonce");
            Instant expiresAt = jwt.getExpiresAt();
            if (!StringUtils.hasText(subject)
                    || !APPLE_ISSUER.equals(jwt.getIssuer() == null ? null : jwt.getIssuer().toString())
                    || jwt.getAudience().stream().noneMatch(clientIds::contains)
                    || expiresAt == null
                    || !expiresAt.isAfter(Instant.now(clock))
                    || !constantTimeEquals(expectedNonce.trim(), nonce)) {
                throw failure();
            }
            String email = jwt.getClaimAsString("email");
            return new AppleIdentity(
                    subject.trim(), StringUtils.hasText(email) ? email.trim().toLowerCase(Locale.ROOT) : null);
        } catch (JwtException exception) {
            throw failure();
        }
    }

    private static boolean constantTimeEquals(String expected, String actual) {
        if (actual == null) return false;
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8));
    }

    private static List<String> parseClientIds(String configured) {
        if (!StringUtils.hasText(configured)) return List.of();
        return Arrays.stream(configured.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
    }

    private static BadCredentialsException failure() {
        return new BadCredentialsException(AUTHENTICATION_FAILED);
    }
}
