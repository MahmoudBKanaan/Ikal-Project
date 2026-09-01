package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.ikal.ops.audit.AuditService;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class IkalCompanyAccessPolicyTest {

    @Mock
    private UserPermissionQueryService queryService;

    @Mock
    private AuditService auditService;

    @Test
    void grantsOwnCompanyWhenPermissionIsPresent() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("security.user.manage"),
                Set.of(ResolvedScope.of(ScopeType.IKAL_COMPANY, companyId)));
        RequiredScope scope = RequiredScope.ikalCompany(companyId);
        PermissionService service = service();

        assertThat(service.hasPermission(user, "security.user.manage", scope)).isTrue();
        service.require(user, "security.user.manage", scope);

        verify(auditService, never()).recordPermissionDenied(user, "security.user.manage", scope);
    }

    @Test
    void deniesAnotherCompanyAndAuditsTheAttempt() {
        CurrentUser user = user(UUID.randomUUID(), Set.of("security.user.manage"), Set.of());
        RequiredScope foreignCompany = RequiredScope.ikalCompany(UUID.randomUUID());
        PermissionService service = service();

        assertThat(service.hasPermission(user, "security.user.manage", foreignCompany)).isFalse();
        assertThatThrownBy(() -> service.require(user, "security.user.manage", foreignCompany))
                .isInstanceOf(AccessDeniedException.class);

        verify(auditService).recordPermissionDenied(user, "security.user.manage", foreignCompany);
    }

    @Test
    void rejectsForeignCompanyEvenWhenItAppearsInResolvedScopes() {
        UUID ownCompanyId = UUID.randomUUID();
        UUID foreignCompanyId = UUID.randomUUID();
        CurrentUser user = user(
                ownCompanyId,
                Set.of("security.scope.manage"),
                Set.of(
                        ResolvedScope.of(ScopeType.IKAL_COMPANY, ownCompanyId),
                        ResolvedScope.of(ScopeType.IKAL_COMPANY, foreignCompanyId)));

        assertThat(RequiredScope.ikalCompany(ownCompanyId).isSatisfiedBy(user)).isTrue();
        assertThat(RequiredScope.ikalCompany(foreignCompanyId).isSatisfiedBy(user)).isFalse();
    }

    @Test
    void ceoBroadAccessDoesNotCrossTheCompanyTenantBoundary() {
        UUID ownCompanyId = UUID.randomUUID();
        CurrentUser ceo = user(ownCompanyId, Set.of("ikal.ceo", "security.user.manage"),
                Set.of(ResolvedScope.of(ScopeType.IKAL_COMPANY, ownCompanyId)));

        assertThat(RequiredScope.ikalCompany(ownCompanyId).isSatisfiedBy(ceo)).isTrue();
        assertThat(RequiredScope.ikalCompany(UUID.randomUUID()).isSatisfiedBy(ceo)).isFalse();
        assertThat(RequiredScope.brand(UUID.randomUUID()).isSatisfiedBy(ceo)).isTrue();
    }

    @Test
    void scopeTypeMustMatchEvenWhenResourceIdEqualsCompanyId() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(
                UUID.randomUUID(),
                Set.of("security.permission.read"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, companyId)));

        assertThat(RequiredScope.ikalCompany(companyId).isSatisfiedBy(user)).isFalse();
    }

    @Test
    void ownCompanyScopeDoesNotReplaceTheRequiredPermission() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of(),
                Set.of(ResolvedScope.of(ScopeType.IKAL_COMPANY, companyId)));
        RequiredScope scope = RequiredScope.ikalCompany(companyId);

        assertThat(service().hasPermission(user, "security.permission.read", scope)).isFalse();
    }

    private PermissionService service() {
        return new PermissionService(queryService, auditService);
    }

    private static CurrentUser user(UUID companyId, Set<String> permissions, Set<ResolvedScope> scopes) {
        return new CurrentUser(UUID.randomUUID(), companyId, "oidc-subject", permissions, scopes);
    }
}
