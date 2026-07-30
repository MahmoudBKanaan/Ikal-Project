package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.service.MfaRequirementResolver;
import jakarta.servlet.FilterChain;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

@ExtendWith(MockitoExtension.class)
class MfaEnforcementFilterTest {
    @Mock private MfaRequirementResolver resolver;
    @Mock private FilterChain chain;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void deniesPrivilegedRequestWithoutMfaEvidence() throws Exception {
        when(resolver.currentUserRequiresMfa()).thenReturn(true);
        authenticate(jwt(null, null));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/security/users");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new MfaEnforcementFilter(resolver).doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(403);
        verify(chain, never()).doFilter(request, response);
    }

    @Test
    void allowsPrivilegedRequestWithPasswordAndOtpAmr() throws Exception {
        when(resolver.currentUserRequiresMfa()).thenReturn(true);
        authenticate(jwt(List.of("pwd", "otp"), null));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/security/users");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new MfaEnforcementFilter(resolver).doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
    }

    @Test
    void deniesPrivilegedRequestWhenAmrContainsOnlyPasswordOrOnlySecondFactor() throws Exception {
        assertThat(MfaEnforcementFilter.hasMfaEvidence(jwt(List.of("pwd"), null))).isFalse();
        assertThat(MfaEnforcementFilter.hasMfaEvidence(jwt(List.of("otp"), null))).isFalse();
        assertThat(MfaEnforcementFilter.hasMfaEvidence(jwt(List.of("pwd", "sms"), null))).isFalse();

        when(resolver.currentUserRequiresMfa()).thenReturn(true);
        authenticate(jwt(List.of("pwd"), null));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/security/users");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new MfaEnforcementFilter(resolver).doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(403);
        verify(chain, never()).doFilter(request, response);
    }

    @Test
    void allowsOrdinaryAuthenticatedRequestWithoutMfaEvidence() throws Exception {
        when(resolver.currentUserRequiresMfa()).thenReturn(false);
        authenticate(jwt(List.of("pwd"), null));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/brands");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new MfaEnforcementFilter(resolver).doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
    }

    @Test
    void acceptsExplicitMfaVerifiedClaimAndSkipsPublicAuthPaths() throws Exception {
        assertThat(MfaEnforcementFilter.hasMfaEvidence(jwt(null, true))).isTrue();
        assertThat(MfaEnforcementFilter.hasMfaEvidence(jwt(List.of("pwd"), null))).isFalse();

        authenticate(jwt(null, null));
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        MockHttpServletResponse response = new MockHttpServletResponse();
        new MfaEnforcementFilter(resolver).doFilter(request, response, chain);
        verify(chain).doFilter(request, response);
        verify(resolver, never()).currentUserRequiresMfa();
    }

    private static Jwt jwt(List<String> amr, Boolean mfaVerified) {
        Jwt.Builder builder = Jwt.withTokenValue("token").header("alg", "none")
                .subject("user").issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300));
        if (amr != null) builder.claim("amr", amr);
        if (mfaVerified != null) builder.claim("mfa_verified", mfaVerified);
        return builder.build();
    }

    private static void authenticate(Jwt jwt) {
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("test"))));
    }
}
