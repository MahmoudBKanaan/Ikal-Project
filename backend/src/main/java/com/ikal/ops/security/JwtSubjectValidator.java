package com.ikal.ops.security;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.StringUtils;

/** Requires the stable identity subject used to map bearer tokens to application users. */
public final class JwtSubjectValidator implements OAuth2TokenValidator<Jwt> {
    private static final int MAX_SUBJECT_LENGTH = 255;

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        String subject = token == null ? null : token.getSubject();
        if (StringUtils.hasText(subject) && subject.length() <= MAX_SUBJECT_LENGTH) {
            return OAuth2TokenValidatorResult.success();
        }
        return OAuth2TokenValidatorResult.failure(new OAuth2Error(
                "invalid_token", "JWT subject is required and must be at most 255 characters", null));
    }
}
