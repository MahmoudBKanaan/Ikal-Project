package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

class OAuth2ResourceServerConfigTest {

    @Test
    void declaresJwtDecoderBeanForOAuth2ResourceServer() throws Exception {
        Method jwtDecoder = OAuth2ResourceServerConfig.class.getDeclaredMethod(
                "jwtDecoder", String.class, String.class, OAuth2TokenValidator.class);

        assertThat(jwtDecoder.getAnnotation(Bean.class)).isNotNull();
        assertThat(jwtDecoder.getReturnType()).isEqualTo(JwtDecoder.class);
    }

    @Test
    void explicitJwkSetUriDoesNotRequireIssuerDiscoveryDuringDecoderCreation() {
        OAuth2TokenValidator<Jwt> validator = token -> OAuth2TokenValidatorResult.success();

        JwtDecoder decoder = new OAuth2ResourceServerConfig().jwtDecoder(
                "http://localhost:18080/realms/ikal-local",
                "http://localhost:18080/realms/ikal-local/protocol/openid-connect/certs",
                validator);

        assertThat(decoder).isNotNull();
    }

    @Test
    void declaresJwtValidatorBeanForIssuerAndAudienceValidation() throws Exception {
        Method jwtValidator = OAuth2ResourceServerConfig.class.getDeclaredMethod(
                "jwtValidator", String.class, String.class);

        assertThat(jwtValidator.getAnnotation(Bean.class)).isNotNull();
        assertThat(jwtValidator.getReturnType()).isEqualTo(OAuth2TokenValidator.class);
    }

    @Test
    void jwtValidatorAcceptsConfiguredIssuerAndAudience() {
        OAuth2TokenValidator<Jwt> validator = new OAuth2ResourceServerConfig()
                .jwtValidator("https://issuer.example.com/realms/ikal-test", "ikal-ops-api");

        OAuth2TokenValidatorResult result = validator.validate(jwt(
                "https://issuer.example.com/realms/ikal-test",
                "ikal-ops-api"));

        assertThat(result.hasErrors()).isFalse();
    }

    @Test
    void jwtValidatorRejectsTokenFromAnotherIssuer() {
        OAuth2TokenValidator<Jwt> validator = new OAuth2ResourceServerConfig()
                .jwtValidator("https://issuer.example.com/realms/ikal-test", "ikal-ops-api");

        OAuth2TokenValidatorResult result = validator.validate(jwt(
                "https://issuer.example.com/realms/other",
                "ikal-ops-api"));

        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    void jwtValidatorRejectsTokenWithoutIssuer() {
        OAuth2TokenValidator<Jwt> validator = new OAuth2ResourceServerConfig()
                .jwtValidator("https://issuer.example.com/realms/ikal-test", "ikal-ops-api");
        Instant now = Instant.now();
        Jwt token = Jwt.withTokenValue("token")
                .headers(headers -> headers.put("alg", "RS256"))
                .subject("test-user")
                .audience(List.of("ikal-ops-api"))
                .issuedAt(now.minusSeconds(30))
                .expiresAt(now.plusSeconds(300))
                .build();

        assertThat(validator.validate(token).hasErrors()).isTrue();
    }

    @Test
    void jwtIssuerMatchingIsExactAndConfiguredWhitespaceIsNormalized() {
        OAuth2TokenValidator<Jwt> validator = new OAuth2ResourceServerConfig()
                .jwtValidator("  https://issuer.example.com/realms/ikal-test  ", "ikal-ops-api");

        assertThat(validator.validate(jwt(
                "https://issuer.example.com/realms/ikal-test", "ikal-ops-api")).hasErrors()).isFalse();
        assertThat(validator.validate(jwt(
                "https://issuer.example.com/realms/ikal-test/", "ikal-ops-api")).hasErrors()).isTrue();
        assertThat(validator.validate(jwt(
                "HTTPS://ISSUER.EXAMPLE.COM/realms/ikal-test", "ikal-ops-api")).hasErrors()).isTrue();
    }

    @Test
    void jwtValidatorRejectsTokenForAnotherAudience() {
        OAuth2TokenValidator<Jwt> validator = new OAuth2ResourceServerConfig()
                .jwtValidator("https://issuer.example.com/realms/ikal-test", "ikal-ops-api");

        OAuth2TokenValidatorResult result = validator.validate(jwt(
                "https://issuer.example.com/realms/ikal-test",
                "other-api"));

        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    void jwtValidatorRejectsExpiredToken() {
        OAuth2TokenValidator<Jwt> validator = new OAuth2ResourceServerConfig()
                .jwtValidator("https://issuer.example.com/realms/ikal-test", "ikal-ops-api");
        Instant now = Instant.now();

        OAuth2TokenValidatorResult result = validator.validate(jwt(
                "https://issuer.example.com/realms/ikal-test",
                "ikal-ops-api",
                now.minusSeconds(900),
                now.minusSeconds(300),
                now.minusSeconds(900)));

        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    void jwtValidatorRejectsTokenBeforeNotBeforeTime() {
        OAuth2TokenValidator<Jwt> validator = new OAuth2ResourceServerConfig()
                .jwtValidator("https://issuer.example.com/realms/ikal-test", "ikal-ops-api");
        Instant now = Instant.now();

        OAuth2TokenValidatorResult result = validator.validate(jwt(
                "https://issuer.example.com/realms/ikal-test",
                "ikal-ops-api",
                now.minusSeconds(30),
                now.plusSeconds(300),
                now.plusSeconds(300)));

        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    void jwtValidatorRejectsTokenWithoutStableSubject() {
        OAuth2TokenValidator<Jwt> validator = new OAuth2ResourceServerConfig()
                .jwtValidator("https://issuer.example.com/realms/ikal-test", "ikal-ops-api");
        Instant now = Instant.now();
        Jwt token = Jwt.withTokenValue("token")
                .headers(headers -> headers.put("alg", "RS256"))
                .issuer("https://issuer.example.com/realms/ikal-test")
                .audience(List.of("ikal-ops-api"))
                .issuedAt(now.minusSeconds(30))
                .expiresAt(now.plusSeconds(300))
                .build();

        assertThat(validator.validate(token).hasErrors()).isTrue();
    }

    @Test
    void jwtValidatorRequiresConfiguredIssuer() {
        assertThatThrownBy(() -> new OAuth2ResourceServerConfig().jwtValidator(" ", "ikal-ops-api"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("JWT issuer URI");
    }

    @Test
    void jwtValidatorRequiresConfiguredAudience() {
        assertThatThrownBy(() -> new OAuth2ResourceServerConfig()
                        .jwtValidator("https://issuer.example.com/realms/ikal-test", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("JWT audience");
    }

    private static Jwt jwt(String issuer, String audience) {
        Instant now = Instant.now();
        return jwt(issuer, audience, now.minusSeconds(30), now.plusSeconds(300), now.minusSeconds(30));
    }

    private static Jwt jwt(
            String issuer,
            String audience,
            Instant issuedAt,
            Instant expiresAt,
            Instant notBefore) {
        return Jwt.withTokenValue("token")
                .headers(headers -> headers.putAll(Map.of("alg", "none")))
                .issuer(issuer)
                .subject("test-user")
                .audience(List.of(audience))
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .notBefore(notBefore)
                .build();
    }
}
