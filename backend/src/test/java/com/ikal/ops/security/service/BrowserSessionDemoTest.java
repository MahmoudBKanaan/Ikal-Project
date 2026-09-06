package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.UserPermissionQueryService;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.dto.EmailPasswordLoginResponse;
import com.ikal.ops.security.repository.UserIdentityRepository;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

class BrowserSessionDemoTest {
    @AfterEach
    void clearContext() { SecurityContextHolder.clearContext(); }

    @Test
    void rotatesAnExistingSessionAndStoresOnlyServerSideAuthentication() {
        var identities = mock(UserIdentityRepository.class);
        var permissions = mock(UserPermissionQueryService.class);
        var user = UUID.randomUUID();
        when(identities.findByUserId(user)).thenReturn(List.of(new UserIdentity(
                user, LoginProvider.LOCAL_PASSWORD, user.toString(), "manager@demo.ikal.test",
                null, true, Instant.now())));
        when(permissions.getEffectivePermissions(user)).thenReturn(Set.of("brand.read"));
        var service = new BrowserSessionService(identities, permissions, true);
        var request = new MockHttpServletRequest();
        String oldId = request.getSession().getId();
        service.establishAfterLogin(new EmailPasswordLoginResponse(
                user, UUID.randomUUID(), UserType.INTERNAL, false, false), request);
        assertThat(request.getSession().getId()).isNotEqualTo(oldId);
        assertThat(request.getSession().getAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY)).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getName())
                .isEqualTo(user.toString());
    }

    @Test
    void mfaAndPasswordResetRequirementsNeverCreateASession() {
        var service = new BrowserSessionService(mock(UserIdentityRepository.class),
                mock(UserPermissionQueryService.class), true);
        for (boolean mfa : new boolean[]{true, false}) {
            var request = new MockHttpServletRequest();
            service.establishAfterLogin(new EmailPasswordLoginResponse(
                    UUID.randomUUID(), UUID.randomUUID(), UserType.INTERNAL, mfa, !mfa), request);
            assertThat(request.getSession(false)).isNull();
        }
    }
}
