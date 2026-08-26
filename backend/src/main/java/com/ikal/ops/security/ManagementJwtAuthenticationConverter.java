package com.ikal.ops.security;

import java.util.Objects;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/** Projects backend-owned permissions into Spring method-security authorities. */
@Component
public class ManagementJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final CurrentUserResolver currentUserResolver;

    public ManagementJwtAuthenticationConverter(CurrentUserResolver currentUserResolver) {
        this.currentUserResolver = Objects.requireNonNull(currentUserResolver, "currentUserResolver is required");
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        CurrentUser currentUser = currentUserResolver.resolveSubject(jwt.getSubject());
        var authorities = currentUser.permissions().stream()
                .map(SimpleGrantedAuthority::new)
                .toList();
        return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
    }
}
