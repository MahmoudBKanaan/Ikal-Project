package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.api.DisableUserResponse;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.RefreshToken;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserAccessScope;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.RefreshTokenRepository;
import com.ikal.ops.security.repository.UserAccessScopeRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class AccountDisableServiceTest {

    private static final Instant NOW = Instant.parse("2026-07-13T09:00:00Z");
    private static final UUID COMPANY_ID = UUID.randomUUID();
    private static final UUID ACTOR_ID = UUID.randomUUID();
    private static final UUID TARGET_ID = UUID.randomUUID();

    @Mock private AppUserRepository appUserRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private CurrentUserResolver currentUserResolver;
    @Mock private PermissionService permissionService;
    @Mock private AuditService auditService;
    @Mock private CustomerBiometricDeviceService biometricDeviceService;
    @Mock private UserAccessScopeRepository userAccessScopeRepository;

    private AccountDisableService service;

    @BeforeEach
    void setUp() {
        service = new AccountDisableService(
                appUserRepository,
                refreshTokenRepository,
                currentUserResolver,
                permissionService,
                auditService,
                biometricDeviceService,
                userAccessScopeRepository,
                Clock.fixed(NOW, ZoneOffset.UTC));
        when(currentUserResolver.currentUser())
                .thenReturn(new CurrentUser(ACTOR_ID, COMPANY_ID, "admin", Set.of(), Set.of()));
    }

    @Test
    void disablesScopedAccountAndRevokesEveryActiveRefreshToken() {
        AppUser target = new AppUser(COMPANY_ID, "user@ikal.sa", "User");
        RefreshToken first = token(1);
        RefreshToken second = token(2);
        when(appUserRepository.findAccessibleById(TARGET_ID, COMPANY_ID)).thenReturn(Optional.of(target));
        when(refreshTokenRepository.findByUserIdAndRevokedAtIsNull(TARGET_ID))
                .thenReturn(List.of(first, second));
        UserAccessScope assignment = new UserAccessScope(TARGET_ID, UUID.randomUUID());
        when(userAccessScopeRepository.findByUserIdAndDeletedAtIsNull(TARGET_ID))
                .thenReturn(List.of(assignment));

        DisableUserResponse response = service.disableUser(TARGET_ID, "Employment ended");

        assertThat(target.getStatus()).isEqualTo(UserStatus.DISABLED);
        assertThat(response).isEqualTo(new DisableUserResponse(TARGET_ID, UserStatus.DISABLED, 2));
        assertThat(first.getRevokedAt()).isEqualTo(NOW);
        assertThat(first.getRevocationReason()).isEqualTo("ACCOUNT_DISABLED");
        assertThat(second.getRevokedAt()).isEqualTo(NOW);
        verify(appUserRepository).save(target);
        verify(refreshTokenRepository).saveAll(List.of(first, second));
        assertThat(assignment.isDeleted()).isTrue();
        verify(userAccessScopeRepository).save(assignment);
        verify(auditService).recordScopeRemoved(
                COMPANY_ID, ACTOR_ID, TARGET_ID, assignment.getAccessScopeId());
        verify(auditService).recordUserDisabled(
                COMPANY_ID, ACTOR_ID, TARGET_ID, "Employment ended");
    }

    @Test
    void compatibilityMethodDelegatesToProductionDisableBehavior() {
        AppUser target = new AppUser(COMPANY_ID, "user@ikal.sa", "User");
        when(appUserRepository.findAccessibleById(TARGET_ID, COMPANY_ID)).thenReturn(Optional.of(target));
        when(refreshTokenRepository.findByUserIdAndRevokedAtIsNull(TARGET_ID)).thenReturn(List.of());

        DisableUserResponse response = service.disable(TARGET_ID, "Policy decision");

        assertThat(response.status()).isEqualTo(UserStatus.DISABLED);
        verify(appUserRepository).save(target);
        verify(auditService).recordUserDisabled(
                COMPANY_ID, ACTOR_ID, TARGET_ID, "Policy decision");
    }

    @Test
    void doesNotRevealWhetherAnOutOfScopeUserExists() {
        when(appUserRepository.findAccessibleById(TARGET_ID, COMPANY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.disable(TARGET_ID, "Policy violation"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        verify(refreshTokenRepository, never()).findByUserIdAndRevokedAtIsNull(TARGET_ID);
        verify(auditService, never()).recordUserDisabled(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void preventsAdministratorFromDisablingOwnAccount() {
        assertThatThrownBy(() -> service.disable(ACTOR_ID, "Mistake"))
                .isInstanceOf(AccessDeniedException.class);
        verify(appUserRepository, never()).findAccessibleById(ACTOR_ID, COMPANY_ID);
        verify(auditService, never()).recordUserDisabled(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void requiresUserManageBeforeLookingUpDisableTarget() {
        CurrentUser actor = new CurrentUser(ACTOR_ID, COMPANY_ID, "admin", Set.of(), Set.of());
        org.mockito.Mockito.doThrow(new AccessDeniedException("denied"))
                .when(permissionService)
                .require(actor, "security.user.manage", RequiredScope.ikalCompany(COMPANY_ID));

        assertThatThrownBy(() -> service.disableUser(TARGET_ID, "Policy violation"))
                .isInstanceOf(AccessDeniedException.class);
        verify(appUserRepository, never()).findAccessibleById(TARGET_ID, COMPANY_ID);
        verify(refreshTokenRepository, never()).findByUserIdAndRevokedAtIsNull(TARGET_ID);
        verify(auditService, never()).recordUserDisabled(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void repeatedDisableIsIdempotentAndStillClearsNewSessions() {
        AppUser target = new AppUser(COMPANY_ID, "user@ikal.sa", "User");
        target.disable("Previous decision");
        when(appUserRepository.findAccessibleById(TARGET_ID, COMPANY_ID)).thenReturn(Optional.of(target));
        when(refreshTokenRepository.findByUserIdAndRevokedAtIsNull(TARGET_ID)).thenReturn(List.of());

        DisableUserResponse response = service.disable(TARGET_ID, "Repeated request");

        assertThat(response.revokedRefreshTokens()).isZero();
        verify(appUserRepository, never()).save(target);
        verify(refreshTokenRepository, never()).saveAll(List.of());
        verify(auditService).recordUserDisabled(
                COMPANY_ID, ACTOR_ID, TARGET_ID, "Repeated request");
    }

    private RefreshToken token(int suffix) {
        return new RefreshToken(
                TARGET_ID,
                String.format("%064x", suffix),
                UUID.randomUUID(),
                NOW.minusSeconds(60),
                NOW.plusSeconds(3600));
    }
}
