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
import org.springframework.security.web.csrf.CsrfFilter;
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
            .withBean(SafeAuthenticationEntryPoint.class,
                    () -> org.mockito.Mockito.mock(SafeAuthenticationEntryPoint.class))
            .withBean(LocalMobileAuthenticationFilter.class,
                    () -> org.mockito.Mockito.mock(LocalMobileAuthenticationFilter.class))
            .withBean(MfaEnforcementFilter.class, () -> org.mockito.Mockito.mock(MfaEnforcementFilter.class))
            .withBean(AuditingAccessDeniedHandler.class,
                    () -> org.mockito.Mockito.mock(AuditingAccessDeniedHandler.class))
            .withPropertyValues("ikal.cors.allowed-origins=http://localhost:6002, http://localhost:6001")
            .withBean(JwtDecoder.class, () -> token -> Jwt.withTokenValue(token)
                    .headers(headers -> headers.putAll(Map.of("alg", "none")))
                    .claim("sub", "test-user")
                    .issuedAt(Instant.now())
                    .expiresAt(Instant.now().plusSeconds(300))
                    .build());

    @Test
    void createsSecurityFilterChainForJwtProtectedApi() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(SecurityFilterChain.class);
            assertThat(context.getBean(SecurityFilterChain.class).getFilters())
                    .noneMatch(CsrfFilter.class::isInstance);
        });
    }

    @Test
    void enablesCsrfFilterWhenCookieBasedBrowserSessionsAreEnabled() {
        contextRunner
                .withPropertyValues("ikal.security.cookie-sessions-enabled=true")
                .run(context -> assertThat(context.getBean(SecurityFilterChain.class).getFilters())
                        .anyMatch(CsrfFilter.class::isInstance));
    }

    @Test
    void recognizesOnlyExplicitTokenAuthorizationForCsrfExclusion() {
        MockHttpServletRequest bearer = new MockHttpServletRequest();
        bearer.addHeader("Authorization", "Bearer signed-token");
        MockHttpServletRequest local = new MockHttpServletRequest();
        local.addHeader("Authorization", "Local signed-token");
        MockHttpServletRequest missingToken = new MockHttpServletRequest();
        missingToken.addHeader("Authorization", "Bearer ");
        MockHttpServletRequest unsupported = new MockHttpServletRequest();
        unsupported.addHeader("Authorization", "Basic credentials");

        assertThat(SecurityConfig.hasExplicitTokenAuthorization(bearer)).isTrue();
        assertThat(SecurityConfig.hasExplicitTokenAuthorization(local)).isTrue();
        assertThat(SecurityConfig.hasExplicitTokenAuthorization(missingToken)).isFalse();
        assertThat(SecurityConfig.hasExplicitTokenAuthorization(unsupported)).isFalse();
        assertThat(SecurityConfig.hasExplicitTokenAuthorization(new MockHttpServletRequest()))
                .isFalse();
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
                    .containsExactly("http://localhost:6002", "http://localhost:6001");
            assertThat(configuration.getAllowedOrigins()).doesNotContain("*");
            assertThat(configuration.getAllowedMethods())
                    .containsExactlyElementsOf(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
            assertThat(configuration.getAllowedHeaders())
                    .contains("Authorization", "Content-Type", "X-Request-Id");
            assertThat(configuration.getAllowedHeaders()).doesNotContain("*");
            assertThat(configuration.getExposedHeaders())
                    .containsExactly("X-Request-Id", "X-Correlation-Id");
            assertThat(configuration.getAllowCredentials()).isFalse();
            assertThat(configuration.getMaxAge()).isEqualTo(3600L);
        });
    }
}
