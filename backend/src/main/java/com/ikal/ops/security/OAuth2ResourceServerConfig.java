package com.ikal.ops.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.util.StringUtils;

@Configuration(proxyBeanMethods = false)
public class OAuth2ResourceServerConfig {

    @Bean
    @org.springframework.context.annotation.Profile("!demo")
    JwtDecoder jwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuerUri,
            @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri:}") String jwkSetUri,
            OAuth2TokenValidator<Jwt> jwtValidator) {
        NimbusJwtDecoder jwtDecoder = StringUtils.hasText(jwkSetUri)
                ? NimbusJwtDecoder.withJwkSetUri(jwkSetUri.trim()).build()
                : JwtDecoders.fromIssuerLocation(normalizeIssuer(issuerUri));
        jwtDecoder.setJwtValidator(jwtValidator);
        return jwtDecoder;
    }

    @Bean
    OAuth2TokenValidator<Jwt> jwtValidator(
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuerUri,
            @Value("${ikal.api.audience}") String audience) {
        String normalizedIssuer = normalizeIssuer(issuerUri);

        OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefault(),
                new JwtIssuerValidator(normalizedIssuer),
                new JwtAudienceValidator(audience),
                new JwtSubjectValidator(),
                new JwtRequiredTimeClaimsValidator());
        return validator;
    }

    private static String normalizeIssuer(String issuerUri) {
        if (!StringUtils.hasText(issuerUri)) {
            throw new IllegalArgumentException("JWT issuer URI must not be blank");
        }
        return issuerUri.trim();
    }
}
