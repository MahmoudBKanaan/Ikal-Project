package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

class SecurityConfigTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    SecurityAutoConfiguration.class,
                    SecurityFilterAutoConfiguration.class,
                    OAuth2ResourceServerAutoConfiguration.class))
            .withUserConfiguration(SecurityConfig.class)
            .withPropertyValues("ikal.cors.allowed-origins=http://localhost:3000, http://localhost:5173")
            .withBean(JwtDecoder.class, () -> token -> Jwt.withTokenValue(token)
                    .headers(headers -> headers.putAll(Map.of("alg", "none")))
                    .claim("sub", "test-user")
                    .issuedAt(Instant.now())
                    .expiresAt(Instant.now().plusSeconds(300))
                    .build());

    @Test
    void createsSecurityFilterChainForJwtProtectedApi() {
        contextRunner.run(context -> assertThat(context).hasSingleBean(SecurityFilterChain.class));
    }

    @Test
    void enablesMethodSecurityForAccessPolicyChecks() {
        assertThat(SecurityConfig.class.getAnnotation(EnableMethodSecurity.class)).isNotNull();
    }

    @Test
    void createsCorsAllowlistFromConfiguredOrigins() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(CorsConfigurationSource.class);

            CorsConfigurationSource source = context.getBean(CorsConfigurationSource.class);
            CorsConfiguration configuration = source.getCorsConfiguration(new MockHttpServletRequest("GET", "/api/v1/test"));

            assertThat(configuration).isNotNull();
            assertThat(configuration.getAllowedOrigins())
                    .containsExactly("http://localhost:3000", "http://localhost:5173");
            assertThat(configuration.getAllowedMethods())
                    .containsExactlyElementsOf(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
            assertThat(configuration.getAllowedHeaders())
                    .contains("Authorization", "Content-Type", "X-Request-Id");
            assertThat(configuration.getAllowCredentials()).isFalse();
        });
    }
}
