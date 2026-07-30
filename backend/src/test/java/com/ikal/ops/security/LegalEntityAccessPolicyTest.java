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
class LegalEntityAccessPolicyTest {

    @Mock
    private UserPermissionQueryService queryService;

    @Mock
    private AuditService auditService;

    @Test
    void grantsExactLegalEntityScopeWhenPermissionIsPresent() {
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("legal_entity.read"),
                Set.of(ResolvedScope.of(ScopeType.LEGAL_ENTITY, legalEntityId)));
        RequiredScope scope = RequiredScope.legalEntity(legalEntityId);
        PermissionService service = service();

        assertThat(service.hasPermission(user, "legal_entity.read", scope)).isTrue();
        service.require(user, "legal_entity.read", scope);

        verify(auditService, never()).recordPermissionDenied(user, "legal_entity.read", scope);
    }

    @Test
    void grantsExactLegalEntityManageScopeWhenPermissionIsPresent() {
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("legal_entity.manage"),
                Set.of(ResolvedScope.of(ScopeType.LEGAL_ENTITY, legalEntityId)));
        RequiredScope scope = RequiredScope.legalEntity(legalEntityId);
        PermissionService service = service();

        assertThat(service.hasPermission(user, "legal_entity.manage", scope)).isTrue();
        service.require(user, "legal_entity.manage", scope);

        verify(auditService, never()).recordPermissionDenied(user, "legal_entity.manage", scope);
    }

    @Test
    void deniesDifferentLegalEntityAndAuditsTheAttempt() {
        UUID assignedLegalEntityId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("legal_entity.manage"),
                Set.of(ResolvedScope.of(ScopeType.LEGAL_ENTITY, assignedLegalEntityId)));
        RequiredScope requestedScope = RequiredScope.legalEntity(UUID.randomUUID());
        PermissionService service = service();

        assertThat(service.hasPermission(user, "legal_entity.manage", requestedScope)).isFalse();
        assertThatThrownBy(() -> service.require(user, "legal_entity.manage", requestedScope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: legal_entity.manage");

        verify(auditService).recordPermissionDenied(user, "legal_entity.manage", requestedScope);
    }

    @Test
    void legalEntityScopeDoesNotReplaceTheRequiredPermission() {
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("organization.department.read"),
                Set.of(ResolvedScope.of(ScopeType.LEGAL_ENTITY, legalEntityId)));
        RequiredScope scope = RequiredScope.legalEntity(legalEntityId);

        assertThat(service().hasPermission(user, "hr.employee.sensitive.read", scope)).isFalse();
    }

    @Test
    void brandScopeDoesNotSatisfyLegalEntityScopeWithSameResourceId() {
        UUID sharedId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("hr.employee.sensitive.read"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, sharedId)));

        assertThat(service().hasPermission(
                        user,
                        "hr.employee.sensitive.read",
                        RequiredScope.legalEntity(sharedId)))
                .isFalse();
    }

    @Test
    void outletAndKitchenScopesDoNotSatisfyLegalEntityScopeWithSameResourceId() {
        UUID sharedId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("legal_entity.read"),
                Set.of(
                        ResolvedScope.of(ScopeType.OUTLET, sharedId),
                        ResolvedScope.of(ScopeType.KITCHEN, sharedId)));
        RequiredScope legalEntityScope = RequiredScope.legalEntity(sharedId);

        assertThat(service().hasPermission(user, "legal_entity.read", legalEntityScope)).isFalse();
    }

    @Test
    void legalEntityScopeWithoutRequiredPermissionIsDeniedAndAudited() {
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("legal_entity.read"),
                Set.of(ResolvedScope.of(ScopeType.LEGAL_ENTITY, legalEntityId)));
        RequiredScope scope = RequiredScope.legalEntity(legalEntityId);
        PermissionService service = service();

        assertThatThrownBy(() -> service.require(user, "legal_entity.manage", scope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: legal_entity.manage");

        verify(auditService).recordPermissionDenied(user, "legal_entity.manage", scope);
    }

    @Test
    void companyScopeDoesNotImplicitlyGrantLegalEntityScope() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(),
                companyId,
                "oidc-subject",
                Set.of("legal_entity.read"),
                Set.of(ResolvedScope.of(ScopeType.IKAL_COMPANY, companyId)));

        assertThat(service().hasPermission(
                        user,
                        "legal_entity.read",
                        RequiredScope.legalEntity(legalEntityId)))
                .isFalse();
    }

    @Test
    void ceoBroadAccessAllowsLegalEntityScopeAndIsAudited() {
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser ceo = user(Set.of("ikal.ceo", "organization.department.manage"), Set.of());
        RequiredScope scope = RequiredScope.legalEntity(legalEntityId);
        PermissionService service = service();

        service.require(ceo, "organization.department.manage", scope);

        verify(auditService).recordCeoBroadAccess(ceo, "organization.department.manage", scope);
        verify(auditService, never()).recordPermissionDenied(ceo, "organization.department.manage", scope);
    }

    @Test
    void explicitLegalEntityScopeForCeoDoesNotRecordBroadAccess() {
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser ceo = user(
                Set.of("ikal.ceo", "organization.department.manage"),
                Set.of(ResolvedScope.of(ScopeType.LEGAL_ENTITY, legalEntityId)));
        RequiredScope scope = RequiredScope.legalEntity(legalEntityId);

        service().require(ceo, "organization.department.manage", scope);

        verify(auditService, never()).recordCeoBroadAccess(ceo, "organization.department.manage", scope);
    }

    private PermissionService service() {
        return new PermissionService(queryService, auditService);
    }

    private static CurrentUser user(Set<String> permissions, Set<ResolvedScope> scopes) {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "oidc-subject", permissions, scopes);
    }
}
