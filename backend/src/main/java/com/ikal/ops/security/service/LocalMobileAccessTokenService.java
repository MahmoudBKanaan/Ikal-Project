package com.ikal.ops.security.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** Local-only signed access credentials for physical mobile development builds. */
@Service
public class LocalMobileAccessTokenService {
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final String VERSION = "v1";

    private final boolean enabled;
    private final byte[] secret;
    private final Duration ttl;
    private final Clock clock;

    @Autowired
    public LocalMobileAccessTokenService(
            @Value("${ikal.auth.local-mobile-sessions.enabled:false}") boolean enabled,
            @Value("${ikal.auth.local-mobile-sessions.secret:}") String secret,
            @Value("${ikal.auth.local-mobile-sessions.access-token-ttl:PT15M}") Duration ttl) {
        this(enabled, secret, ttl, Clock.systemUTC());
    }

    LocalMobileAccessTokenService(boolean enabled, String secret, Duration ttl, Clock clock) {
        this.enabled = enabled;
        this.ttl = Objects.requireNonNull(ttl, "ttl is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
        if (ttl.isNegative() || ttl.isZero()) throw new IllegalArgumentException("ttl must be positive");
        String configured = secret == null ? "" : secret.trim();
        if (enabled && configured.length() < 32) {
            throw new IllegalStateException("Local mobile session secret must contain at least 32 characters");
        }
        this.secret = configured.getBytes(StandardCharsets.UTF_8);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public AccessCredential issue(UUID userId) {
        if (!enabled) throw new IllegalStateException("Local mobile sessions are disabled");
        Instant issuedAt = Instant.now(clock);
        Instant expiresAt = issuedAt.plus(ttl);
        String payload = userId + ":" + issuedAt.getEpochSecond() + ":" + expiresAt.getEpochSecond()
                + ":" + UUID.randomUUID();
        String encodedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        String signingInput = VERSION + "." + encodedPayload;
        String signature = Base64.getUrlEncoder().withoutPadding().encodeToString(sign(signingInput));
        return new AccessCredential(signingInput + "." + signature, "Local", issuedAt, expiresAt);
    }

    public Optional<VerifiedAccessCredential> verify(String rawToken) {
        if (!enabled || !StringUtils.hasText(rawToken)) return Optional.empty();
        try {
            String[] parts = rawToken.trim().split("\\.", -1);
            if (parts.length != 3 || !VERSION.equals(parts[0])) return Optional.empty();
            byte[] presentedSignature = Base64.getUrlDecoder().decode(parts[2]);
            byte[] expectedSignature = sign(parts[0] + "." + parts[1]);
            if (!MessageDigest.isEqual(expectedSignature, presentedSignature)) return Optional.empty();
            String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
            String[] fields = payload.split(":", -1);
            if (fields.length != 4) return Optional.empty();
            UUID userId = UUID.fromString(fields[0]);
            Instant issuedAt = Instant.ofEpochSecond(Long.parseLong(fields[1]));
            Instant expiresAt = Instant.ofEpochSecond(Long.parseLong(fields[2]));
            UUID.fromString(fields[3]);
            Instant now = Instant.now(clock);
            if (expiresAt.isBefore(issuedAt) || now.isBefore(issuedAt) || !now.isBefore(expiresAt)) {
                return Optional.empty();
            }
            return Optional.of(new VerifiedAccessCredential(userId, issuedAt, expiresAt));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private byte[] sign(String value) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
            return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Local mobile credential signing is unavailable", exception);
        }
    }

    public record AccessCredential(String token, String tokenType, Instant issuedAt, Instant expiresAt) {}
    public record VerifiedAccessCredential(UUID userId, Instant issuedAt, Instant expiresAt) {}
}
