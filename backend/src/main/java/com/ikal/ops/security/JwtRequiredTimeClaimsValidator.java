package com.ikal.ops.security;

import java.time.Instant;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/** Requires a bounded JWT lifetime in addition to Spring's expiry/not-before checks. */
public final class JwtRequiredTimeClaimsValidator implements OAuth2TokenValidator<Jwt> {
    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        Instant issuedAt = token == null ? null : token.getIssuedAt();
        Instant expiresAt = token == null ? null : token.getExpiresAt();
        if (issuedAt != null && expiresAt != null && expiresAt.isAfter(issuedAt)) {
            return OAuth2TokenValidatorResult.success();
        }
        return OAuth2TokenValidatorResult.failure(new OAuth2Error(
                "invalid_token", "JWT time claims are invalid", null));
    }
}
