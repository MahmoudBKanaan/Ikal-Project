package com.ikal.ops.security;

import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.UserIdentityRepository;
import com.ikal.ops.security.service.LocalMobileAccessTokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Authenticates the explicit Local scheme used only by local/development mobile builds. */
@Component
public class LocalMobileAuthenticationFilter extends OncePerRequestFilter {
    private static final String PREFIX = "Local ";
    private static final Logger LOGGER = LoggerFactory.getLogger(LocalMobileAuthenticationFilter.class);

    private final LocalMobileAccessTokenService tokenService;
    private final AppUserRepository userRepository;
    private final UserIdentityRepository identityRepository;
    private final CustomerRepository customerRepository;
    private final UserPermissionQueryService permissionQueryService;

    public LocalMobileAuthenticationFilter(
            LocalMobileAccessTokenService tokenService,
            AppUserRepository userRepository,
            UserIdentityRepository identityRepository,
            CustomerRepository customerRepository,
            UserPermissionQueryService permissionQueryService) {
        this.tokenService = Objects.requireNonNull(tokenService, "tokenService is required");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository is required");
        this.identityRepository = Objects.requireNonNull(identityRepository, "identityRepository is required");
        this.customerRepository = Objects.requireNonNull(customerRepository, "customerRepository is required");
        this.permissionQueryService = Objects.requireNonNull(permissionQueryService, "permissionQueryService is required");
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        return !tokenService.isEnabled() || authorization == null || !authorization.startsWith(PREFIX);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String rawToken = request.getHeader("Authorization").substring(PREFIX.length()).trim();
        var verified = tokenService.verify(rawToken);
        verified.flatMap(credential -> userRepository.findById(credential.userId())
                .filter(user -> user.getStatus() == UserStatus.ACTIVE && !user.isDeleted())
                .flatMap(user -> customerRepository.findByAppUserId(user.getId())
                        .filter(customer -> customer.getStatus() == CustomerStatus.ACTIVE && !customer.isDeleted())
                        .flatMap(customer -> identityRepository.findByUserId(user.getId()).stream()
                                .filter(identity -> identity.getProvider() == LoginProvider.LOCAL_PASSWORD)
                                .filter(identity -> identity.isVerified())
                                .findFirst()
                                .map(identity -> new AuthenticatedLocalUser(
                                        user.getId(), identity.getProviderSubject(), credential)))))
                .ifPresent(this::authenticate);
        LOGGER.debug("Local mobile authentication path={} tokenVerified={} authenticated={}",
                request.getRequestURI(), verified.isPresent(),
                SecurityContextHolder.getContext().getAuthentication() != null);
        chain.doFilter(request, response);
    }

    private void authenticate(AuthenticatedLocalUser localUser) {
        var credential = localUser.credential();
        Jwt jwt = Jwt.withTokenValue("local-mobile-session")
                .header("alg", "HS256")
                .subject(localUser.subject())
                .issuedAt(credential.issuedAt())
                .expiresAt(credential.expiresAt())
                .claim("mfa_verified", true)
                .build();
        var authorities = permissionQueryService.getEffectivePermissions(localUser.userId()).stream()
                .map(SimpleGrantedAuthority::new)
                .toList();
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(jwt, authorities, localUser.subject()));
    }

    private record AuthenticatedLocalUser(
            java.util.UUID userId,
            String subject,
            LocalMobileAccessTokenService.VerifiedAccessCredential credential) {}
}
