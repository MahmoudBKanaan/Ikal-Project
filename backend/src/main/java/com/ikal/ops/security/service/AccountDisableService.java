package com.ikal.ops.security.service;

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
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class AccountDisableService {

    private static final String REVOCATION_REASON = "ACCOUNT_DISABLED";

    private final AppUserRepository appUserRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final CurrentUserResolver currentUserResolver;
    private final Clock clock;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final CustomerBiometricDeviceService biometricDeviceService;
    private final UserAccessScopeRepository userAccessScopeRepository;

    @org.springframework.beans.factory.annotation.Autowired
    public AccountDisableService(
            AppUserRepository appUserRepository,
            RefreshTokenRepository refreshTokenRepository,
            CurrentUserResolver currentUserResolver,
            PermissionService permissionService,
            AuditService auditService,
            CustomerBiometricDeviceService biometricDeviceService,
            UserAccessScopeRepository userAccessScopeRepository) {
        this(appUserRepository, refreshTokenRepository, currentUserResolver, permissionService,
                auditService, biometricDeviceService, userAccessScopeRepository, Clock.systemUTC());
    }

    AccountDisableService(
            AppUserRepository appUserRepository,
            RefreshTokenRepository refreshTokenRepository,
            CurrentUserResolver currentUserResolver,
            PermissionService permissionService,
            AuditService auditService,
            CustomerBiometricDeviceService biometricDeviceService,
            UserAccessScopeRepository userAccessScopeRepository,
            Clock clock) {
        this.appUserRepository = Objects.requireNonNull(appUserRepository, "appUserRepository is required");
        this.refreshTokenRepository = Objects.requireNonNull(refreshTokenRepository, "refreshTokenRepository is required");
        this.currentUserResolver = Objects.requireNonNull(currentUserResolver, "currentUserResolver is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.biometricDeviceService = Objects.requireNonNull(
                biometricDeviceService, "biometricDeviceService is required");
        this.userAccessScopeRepository = Objects.requireNonNull(
                userAccessScopeRepository, "userAccessScopeRepository is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional
    public DisableUserResponse disable(UUID userId, String reason) {
        return disableUser(userId, reason);
    }

    /** Disables a company-scoped user and immediately revokes every active refresh token. */
    @Transactional
    public DisableUserResponse disableUser(UUID userId, String reason) {
        Objects.requireNonNull(userId, "userId is required");
        if (!StringUtils.hasText(reason)) {
            throw new IllegalArgumentException("reason is required");
        }

        CurrentUser actor = currentUserResolver.currentUser();
        permissionService.require(
                actor, "security.user.manage", RequiredScope.ikalCompany(actor.ikalCompanyId()));
        if (actor.userId().equals(userId)) {
            throw new AccessDeniedException("An administrator cannot disable their own account");
        }

        AppUser target = appUserRepository.findAccessibleById(userId, actor.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("user"));

        if (target.getStatus() != UserStatus.DISABLED) {
            target.disable(reason.trim());
            appUserRepository.save(target);
        }

        Instant disabledAt = clock.instant();
        List<RefreshToken> activeTokens = refreshTokenRepository.findByUserIdAndRevokedAtIsNull(userId);
        activeTokens.forEach(token -> token.revoke(disabledAt, REVOCATION_REASON));
        if (!activeTokens.isEmpty()) {
            refreshTokenRepository.saveAll(activeTokens);
        }
        biometricDeviceService.revokeAllForUser(userId, REVOCATION_REASON);
        List<UserAccessScope> activeScopes = userAccessScopeRepository.findByUserIdAndDeletedAtIsNull(userId);
        activeScopes.forEach(assignment -> {
            assignment.markDeleted(actor.userId());
            userAccessScopeRepository.save(assignment);
            auditService.recordScopeRemoved(
                    actor.ikalCompanyId(), actor.userId(), userId, assignment.getAccessScopeId());
        });
        auditService.recordUserDisabled(
                actor.ikalCompanyId(), actor.userId(), userId, reason.trim());

        return new DisableUserResponse(userId, UserStatus.DISABLED, activeTokens.size());
    }
}
