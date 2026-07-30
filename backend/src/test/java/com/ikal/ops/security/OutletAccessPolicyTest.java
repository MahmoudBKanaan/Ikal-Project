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
class OutletAccessPolicyTest {

    @Mock
    private UserPermissionQueryService queryService;

    @Mock
    private AuditService auditService;

    @Test
    void grantsExactOutletScopeWhenPermissionIsPresent() {
        UUID outletId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("outlet.read"),
                Set.of(ResolvedScope.of(ScopeType.OUTLET, outletId)));
        RequiredScope scope = RequiredScope.outlet(outletId);
        PermissionService service = service();

        assertThat(service.hasPermission(user, "outlet.read", scope)).isTrue();
        service.require(user, "outlet.read", scope);

        verify(auditService, never()).recordPermissionDenied(user, "outlet.read", scope);
    }

    @Test
    void grantsExactOutletManageScopeWhenPermissionIsPresent() {
        UUID outletId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("outlet.manage"),
                Set.of(ResolvedScope.of(ScopeType.OUTLET, outletId)));
        RequiredScope scope = RequiredScope.outlet(outletId);
        PermissionService service = service();

        assertThat(service.hasPermission(user, "outlet.manage", scope)).isTrue();
        service.require(user, "outlet.manage", scope);

        verify(auditService, never()).recordPermissionDenied(user, "outlet.manage", scope);
    }

    @Test
    void deniesCrossOutletAccessAndAuditsTheAttempt() {
        CurrentUser user = user(
                Set.of("outlet.read"),
                Set.of(ResolvedScope.of(ScopeType.OUTLET, UUID.randomUUID())));
        RequiredScope requestedScope = RequiredScope.outlet(UUID.randomUUID());
        PermissionService service = service();

        assertThat(service.hasPermission(user, "outlet.read", requestedScope)).isFalse();
        assertThatThrownBy(() -> service.require(user, "outlet.read", requestedScope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: outlet.read");

        verify(auditService).recordPermissionDenied(user, "outlet.read", requestedScope);
    }

    @Test
    void outletScopeDoesNotReplaceTheRequiredPermission() {
        UUID outletId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("outlet.read"),
                Set.of(ResolvedScope.of(ScopeType.OUTLET, outletId)));

        assertThat(service().hasPermission(user, "orders.order.read", RequiredScope.outlet(outletId))).isFalse();
    }

    @Test
    void kitchenScopeDoesNotSatisfyOutletScopeWithSameResourceId() {
        UUID sharedId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("outlet.read"),
                Set.of(ResolvedScope.of(ScopeType.KITCHEN, sharedId)));

        assertThat(service().hasPermission(user, "outlet.read", RequiredScope.outlet(sharedId))).isFalse();
    }

    @Test
    void brandScopeDoesNotImplicitlyGrantOutletScope() {
        UUID outletId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("outlet.read"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, UUID.randomUUID())));

        assertThat(service().hasPermission(user, "outlet.read", RequiredScope.outlet(outletId))).isFalse();
    }

    @Test
    void legalEntityScopeDoesNotImplicitlyGrantOutletScope() {
        UUID outletId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("outlet.read"),
                Set.of(ResolvedScope.of(ScopeType.LEGAL_ENTITY, UUID.randomUUID())));

        assertThat(service().hasPermission(user, "outlet.read", RequiredScope.outlet(outletId))).isFalse();
    }

    @Test
    void outletScopeWithoutRequiredPermissionIsDeniedAndAudited() {
        UUID outletId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("outlet.read"),
                Set.of(ResolvedScope.of(ScopeType.OUTLET, outletId)));
        RequiredScope scope = RequiredScope.outlet(outletId);
        PermissionService service = service();

        assertThatThrownBy(() -> service.require(user, "outlet.manage", scope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: outlet.manage");

        verify(auditService).recordPermissionDenied(user, "outlet.manage", scope);
    }

    @Test
    void companyScopeDoesNotImplicitlyGrantOutletScope() {
        UUID companyId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(),
                companyId,
                "oidc-subject",
                Set.of("outlet.read"),
                Set.of());

        assertThat(service().hasPermission(user, "outlet.read", RequiredScope.outlet(outletId))).isFalse();
    }

    @Test
    void ceoBroadAccessAllowsOutletScopeAndIsAudited() {
        UUID outletId = UUID.randomUUID();
        CurrentUser ceo = user(Set.of("ikal.ceo", "outlet.read"), Set.of());
        RequiredScope scope = RequiredScope.outlet(outletId);
        PermissionService service = service();

        service.require(ceo, "outlet.read", scope);

        verify(auditService).recordCeoBroadAccess(ceo, "outlet.read", scope);
        verify(auditService, never()).recordPermissionDenied(ceo, "outlet.read", scope);
    }

    @Test
    void explicitOutletScopeForCeoDoesNotRecordBroadAccess() {
        UUID outletId = UUID.randomUUID();
        CurrentUser ceo = user(
                Set.of("ikal.ceo", "outlet.read"),
                Set.of(ResolvedScope.of(ScopeType.OUTLET, outletId)));
        RequiredScope scope = RequiredScope.outlet(outletId);

        service().require(ceo, "outlet.read", scope);

        verify(auditService, never()).recordCeoBroadAccess(ceo, "outlet.read", scope);
    }

    private PermissionService service() {
        return new PermissionService(queryService, auditService);
    }

    private static CurrentUser user(Set<String> permissions, Set<ResolvedScope> scopes) {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "oidc-subject", permissions, scopes);
    }
}
