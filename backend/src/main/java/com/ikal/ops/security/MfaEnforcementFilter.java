package com.ikal.ops.security;

import com.ikal.ops.security.service.MfaRequirementResolver;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Blocks privileged API access until the trusted JWT proves completion of MFA. */
@Component
public class MfaEnforcementFilter extends OncePerRequestFilter {
    private static final Set<String> SECOND_FACTORS = Set.of("otp", "totp", "webauthn", "hwk", "swk");
    private final MfaRequirementResolver requirementResolver;

    public MfaEnforcementFilter(MfaRequirementResolver requirementResolver) {
        this.requirementResolver = Objects.requireNonNull(requirementResolver, "requirementResolver is required");
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !path.startsWith("/api/v1/") || path.startsWith("/api/v1/auth/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null
                && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof Jwt jwt
                && requirementResolver.currentUserRequiresMfa()
                && !hasMfaEvidence(jwt)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "MFA is required");
            return;
        }
        filterChain.doFilter(request, response);
    }

    static boolean hasMfaEvidence(Jwt jwt) {
        if (Boolean.TRUE.equals(jwt.getClaim("mfa_verified"))) return true;
        Object claim = jwt.getClaim("amr");
        Set<String> methods = new HashSet<>();
        if (claim instanceof Collection<?> collection) {
            collection.stream().filter(Objects::nonNull)
                    .map(Object::toString).map(value -> value.toLowerCase(Locale.ROOT))
                    .forEach(methods::add);
        } else if (claim != null) {
            methods.add(claim.toString().toLowerCase(Locale.ROOT));
        }
        return methods.contains("mfa")
                || (methods.size() >= 2 && methods.stream().anyMatch(SECOND_FACTORS::contains));
    }
}
