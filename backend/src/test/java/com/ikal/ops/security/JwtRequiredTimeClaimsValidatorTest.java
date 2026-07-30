package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

@Tag("unit")
class JwtRequiredTimeClaimsValidatorTest {
    private final JwtRequiredTimeClaimsValidator validator = new JwtRequiredTimeClaimsValidator();

    @Test
    void acceptsTokenWithPositiveBoundedLifetime() {
        Instant issuedAt = Instant.parse("2026-07-13T10:00:00Z");
        assertThat(validator.validate(jwt(issuedAt, issuedAt.plusSeconds(300))).hasErrors()).isFalse();
    }

    @Test
    void rejectsMissingIssuedAtOrExpiration() {
        Instant now = Instant.parse("2026-07-13T10:00:00Z");
        assertThat(validator.validate(jwt(null, now.plusSeconds(300))).hasErrors()).isTrue();
        assertThat(validator.validate(jwt(now, null)).hasErrors()).isTrue();
    }

    @Test
    void rejectsZeroOrNegativeLifetimeAndNullToken() {
        Instant now = Instant.parse("2026-07-13T10:00:00Z");
        Jwt zeroLifetime = mock(Jwt.class);
        when(zeroLifetime.getIssuedAt()).thenReturn(now);
        when(zeroLifetime.getExpiresAt()).thenReturn(now);
        Jwt negativeLifetime = mock(Jwt.class);
        when(negativeLifetime.getIssuedAt()).thenReturn(now);
        when(negativeLifetime.getExpiresAt()).thenReturn(now.minusSeconds(1));
        assertThat(validator.validate(zeroLifetime).hasErrors()).isTrue();
        assertThat(validator.validate(negativeLifetime).hasErrors()).isTrue();
        assertThat(validator.validate(null).hasErrors()).isTrue();
    }

    private static Jwt jwt(Instant issuedAt, Instant expiresAt) {
        Jwt.Builder builder = Jwt.withTokenValue("redacted")
                .headers(headers -> headers.putAll(Map.of("alg", "RS256")))
                .subject("user-123");
        if (issuedAt != null) builder.issuedAt(issuedAt);
        if (expiresAt != null) builder.expiresAt(expiresAt);
        return builder.build();
    }
}
