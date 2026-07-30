package com.ikal.ops.security.service;

import java.time.Clock;
import java.time.Instant;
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

/** Verifies Google ID-token signatures and required OpenID Connect claims. */
@Service
public class GoogleJwtIdentityVerifier implements GoogleIdentityVerifier {

    static final String GOOGLE_JWK_SET_URI = "https://www.googleapis.com/oauth2/v3/certs";
    private static final List<String> GOOGLE_ISSUERS = List.of(
            "https://accounts.google.com", "accounts.google.com");
    private static final String AUTHENTICATION_FAILED = "Authentication failed";

    private final JwtDecoder decoder;
    private final String clientId;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public GoogleJwtIdentityVerifier(@Value("${ikal.auth.google.client-id:}") String clientId) {
        NimbusJwtDecoder jwtDecoder = NimbusJwtDecoder.withJwkSetUri(GOOGLE_JWK_SET_URI).build();
        jwtDecoder.setJwtValidator(JwtValidators.createDefault());
        this.decoder = jwtDecoder;
        this.clientId = clientId == null ? "" : clientId.trim();
        this.clock = Clock.systemUTC();
    }

    GoogleJwtIdentityVerifier(JwtDecoder decoder, String clientId, Clock clock) {
        this.decoder = Objects.requireNonNull(decoder, "decoder is required");
        this.clientId = clientId == null ? "" : clientId.trim();
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Override
    public GoogleIdentity verify(String rawIdToken) {
        if (!StringUtils.hasText(rawIdToken) || !StringUtils.hasText(clientId)) {
            throw failure();
        }
        try {
            Jwt jwt = decoder.decode(rawIdToken);
            String subject = jwt.getSubject();
            String email = jwt.getClaimAsString("email");
            Boolean emailVerified = jwt.getClaim("email_verified");
            Instant expiresAt = jwt.getExpiresAt();
            if (!StringUtils.hasText(subject)
                    || !StringUtils.hasText(email)
                    || !Boolean.TRUE.equals(emailVerified)
                    || !GOOGLE_ISSUERS.contains(jwt.getIssuer() == null ? null : jwt.getIssuer().toString())
                    || !jwt.getAudience().contains(clientId)
                    || expiresAt == null
                    || !expiresAt.isAfter(Instant.now(clock))) {
                throw failure();
            }
            return new GoogleIdentity(subject.trim(), email.trim().toLowerCase(Locale.ROOT));
        } catch (JwtException exception) {
            throw failure();
        }
    }

    private static BadCredentialsException failure() {
        return new BadCredentialsException(AUTHENTICATION_FAILED);
    }
}
