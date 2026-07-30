package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

@Tag("unit")
class JwtSubjectValidatorTest {
    private final JwtSubjectValidator validator = new JwtSubjectValidator();

    @Test
    void acceptsStableNonblankSubject() {
        assertThat(validator.validate(jwt("user-123")).hasErrors()).isFalse();
    }

    @Test
    void rejectsMissingBlankAndOversizedSubjects() {
        assertThat(validator.validate(jwt(null)).hasErrors()).isTrue();
        assertThat(validator.validate(jwt("   ")).hasErrors()).isTrue();
        assertThat(validator.validate(jwt("x".repeat(256))).hasErrors()).isTrue();
    }

    @Test
    void rejectsNullTokenSafely() {
        assertThat(validator.validate(null).hasErrors()).isTrue();
    }

    private static Jwt jwt(String subject) {
        Jwt.Builder builder = Jwt.withTokenValue("redacted-test-token")
                .headers(headers -> headers.putAll(Map.of("alg", "RS256")))
                .issuedAt(Instant.now().minusSeconds(30))
                .expiresAt(Instant.now().plusSeconds(300));
        if (subject != null) builder.subject(subject);
        return builder.build();
    }
}
