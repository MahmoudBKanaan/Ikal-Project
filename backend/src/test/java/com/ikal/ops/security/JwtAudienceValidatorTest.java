package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class JwtAudienceValidatorTest {

    @Test
    void acceptsJwtWithConfiguredAudience() {
        JwtAudienceValidator validator = new JwtAudienceValidator("ikal-ops-api");

        assertThat(validator.validate(jwtWithAudience("ikal-ops-api")).hasErrors()).isFalse();
    }

    @Test
    void acceptsJwtWhenConfiguredAudienceIsOneOfMultipleAudiences() {
        JwtAudienceValidator validator = new JwtAudienceValidator("ikal-ops-api");

        assertThat(validator.validate(jwtWithAudiences(List.of("account-api", "ikal-ops-api"))).hasErrors()).isFalse();
    }

    @Test
    void trimsConfiguredAudienceBeforeValidation() {
        JwtAudienceValidator validator = new JwtAudienceValidator(" ikal-ops-api ");

        assertThat(validator.validate(jwtWithAudience("ikal-ops-api")).hasErrors()).isFalse();
    }

    @Test
    void rejectsJwtForAnotherAudience() {
        JwtAudienceValidator validator = new JwtAudienceValidator("ikal-ops-api");

        assertThat(validator.validate(jwtWithAudience("other-api")).hasErrors()).isTrue();
    }

    @Test
    void rejectsJwtWithoutAudience() {
        JwtAudienceValidator validator = new JwtAudienceValidator("ikal-ops-api");

        assertThat(validator.validate(jwtWithAudiences(List.of())).hasErrors()).isTrue();
    }

    @Test
    void rejectsNullTokenWithoutThrowing() {
        JwtAudienceValidator validator = new JwtAudienceValidator("ikal-ops-api");

        assertThat(validator.validate(null).hasErrors()).isTrue();
    }

    @Test
    void failureUsesStandardCodeWithoutDisclosingConfiguredAudience() {
        JwtAudienceValidator validator = new JwtAudienceValidator("private-ikal-audience");

        var errors = validator.validate(jwtWithAudience("other-api")).getErrors();

        assertThat(errors).singleElement().satisfies(error -> {
            assertThat(error.getErrorCode()).isEqualTo("invalid_token");
            assertThat(error.getDescription())
                    .isEqualTo("JWT audience is invalid")
                    .doesNotContain("private-ikal-audience");
        });
    }

    @Test
    void audienceMatchingIsCaseSensitive() {
        JwtAudienceValidator validator = new JwtAudienceValidator("ikal-ops-api");

        assertThat(validator.validate(jwtWithAudience("IKAL-OPS-API")).hasErrors()).isTrue();
    }

    @Test
    void requiresConfiguredAudience() {
        assertThatThrownBy(() -> new JwtAudienceValidator(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("JWT audience");
    }

    private static Jwt jwtWithAudience(String audience) {
        return jwtWithAudiences(List.of(audience));
    }

    private static Jwt jwtWithAudiences(List<String> audiences) {
        return Jwt.withTokenValue("token")
                .headers(headers -> headers.putAll(Map.of("alg", "none")))
                .claim("sub", "test-user")
                .audience(audiences)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
    }
}
