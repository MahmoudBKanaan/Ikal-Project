package com.ikal.ops.security.service;

import com.ikal.ops.security.UserPermissionQueryService;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.dto.EmailPasswordLoginResponse;
import com.ikal.ops.security.dto.CustomerLoginResponse;
import com.ikal.ops.security.repository.UserIdentityRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;

/**
 * Establishes the approved server-side browser session when cookie sessions are enabled.
 * The local profile enables this for end-to-end development; bearer-token profiles remain stateless.
 */
@Service
public class BrowserSessionService {

    private final UserIdentityRepository identityRepository;
    private final UserPermissionQueryService permissionQueryService;
    private final boolean enabled;

    public BrowserSessionService(
            UserIdentityRepository identityRepository,
            UserPermissionQueryService permissionQueryService,
            @Value("${ikal.security.cookie-sessions-enabled:false}") boolean enabled) {
        this.identityRepository = Objects.requireNonNull(identityRepository, "identityRepository is required");
        this.permissionQueryService =
                Objects.requireNonNull(permissionQueryService, "permissionQueryService is required");
        this.enabled = enabled;
    }

    public void establishAfterLogin(
            EmailPasswordLoginResponse login, HttpServletRequest request) {
        Objects.requireNonNull(login, "login is required");
        Objects.requireNonNull(request, "request is required");
        if (!enabled || login.mfaRequired() || login.passwordResetRequired()) return;
        establish(login.userId(), request);
    }

    public void establishAfterCustomerLogin(
            CustomerLoginResponse login, HttpServletRequest request) {
        Objects.requireNonNull(login, "login is required");
        Objects.requireNonNull(request, "request is required");
        if (!enabled || login.passwordResetRequired()) return;
        establish(login.userId(), request);
    }

    private void establish(java.util.UUID userId, HttpServletRequest request) {

        String subject = identityRepository.findByUserId(userId).stream()
                .filter(identity -> identity.getProvider() == LoginProvider.LOCAL_PASSWORD)
                .filter(identity -> identity.isVerified())
                .map(identity -> identity.getProviderSubject())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Verified local identity is required for browser session"));

        Instant issuedAt = Instant.now();
        Jwt jwt = Jwt.withTokenValue("server-side-browser-session")
                .header("alg", "none")
                .subject(subject)
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plus(8, ChronoUnit.HOURS))
                .claim("mfa_verified", true)
                .build();
        var authorities = permissionQueryService.getEffectivePermissions(userId).stream()
                .map(org.springframework.security.core.authority.SimpleGrantedAuthority::new)
                .toList();
        var authentication = new JwtAuthenticationToken(jwt, authorities, subject);
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        if (request.getSession(false) != null) request.changeSessionId();
        request.getSession(true).setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
    }
}
