package com.ikal.ops.security;

import java.util.Objects;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.StringUtils;

public final class JwtAudienceValidator implements OAuth2TokenValidator<Jwt> {

    private static final String ERROR_CODE = "invalid_token";

    private final String audience;

    public JwtAudienceValidator(String audience) {
        if (!StringUtils.hasText(audience)) {
            throw new IllegalArgumentException("JWT audience must not be blank");
        }
        this.audience = audience.trim();
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        Objects.requireNonNull(token, "token must not be null");

        if (token.getAudience().contains(audience)) {
            return OAuth2TokenValidatorResult.success();
        }

        OAuth2Error error = new OAuth2Error(
                ERROR_CODE,
                "JWT audience must contain " + audience,
                null);
        return OAuth2TokenValidatorResult.failure(error);
    }
}
