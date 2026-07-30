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
class KitchenAccessPolicyTest {

    @Mock
    private UserPermissionQueryService queryService;

    @Mock
    private AuditService auditService;

    @Test
    void grantsExactKitchenScopeWhenPermissionIsPresent() {
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("kitchen.read"),
                Set.of(ResolvedScope.of(ScopeType.KITCHEN, kitchenId)));
        RequiredScope scope = RequiredScope.kitchen(kitchenId);
        PermissionService service = service();

        assertThat(service.hasPermission(user, "kitchen.read", scope)).isTrue();
        service.require(user, "kitchen.read", scope);

        verify(auditService, never()).recordPermissionDenied(user, "kitchen.read", scope);
    }

    @Test
    void grantsExactKitchenManageScopeWhenPermissionIsPresent() {
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("kitchen.manage"),
                Set.of(ResolvedScope.of(ScopeType.KITCHEN, kitchenId)));
        RequiredScope scope = RequiredScope.kitchen(kitchenId);
        PermissionService service = service();

        assertThat(service.hasPermission(user, "kitchen.manage", scope)).isTrue();
        service.require(user, "kitchen.manage", scope);

        verify(auditService, never()).recordPermissionDenied(user, "kitchen.manage", scope);
    }

    @Test
    void deniesCrossKitchenAccessAndAuditsTheAttempt() {
        CurrentUser user = user(
                Set.of("kitchen.read"),
                Set.of(ResolvedScope.of(ScopeType.KITCHEN, UUID.randomUUID())));
        RequiredScope requestedScope = RequiredScope.kitchen(UUID.randomUUID());
        PermissionService service = service();

        assertThat(service.hasPermission(user, "kitchen.read", requestedScope)).isFalse();
        assertThatThrownBy(() -> service.require(user, "kitchen.read", requestedScope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: kitchen.read");

        verify(auditService).recordPermissionDenied(user, "kitchen.read", requestedScope);
    }

    @Test
    void kitchenScopeDoesNotReplaceTheRequiredPermission() {
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("kitchen.read"),
                Set.of(ResolvedScope.of(ScopeType.KITCHEN, kitchenId)));

        assertThat(service().hasPermission(user, "orders.order.read", RequiredScope.kitchen(kitchenId))).isFalse();
    }

    @Test
    void grantsKitchenScopedOrderReadOnlyWithTheOrderReadPermission() {
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("orders.order.read"),
                Set.of(ResolvedScope.of(ScopeType.KITCHEN, kitchenId)));
        RequiredScope scope = RequiredScope.kitchen(kitchenId);
        PermissionService service = service();

        assertThat(service.hasPermission(user, "orders.order.read", scope)).isTrue();
        assertThat(service.hasPermission(user, "orders.order.manage", scope)).isFalse();
        service.require(user, "orders.order.read", scope);

        verify(auditService, never()).recordPermissionDenied(user, "orders.order.read", scope);
    }

    @Test
    void grantsKitchenScopedOrderManagementOnlyWithTheManagePermission() {
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("orders.order.manage"),
                Set.of(ResolvedScope.of(ScopeType.KITCHEN, kitchenId)));
        RequiredScope scope = RequiredScope.kitchen(kitchenId);
        PermissionService service = service();

        assertThat(service.hasPermission(user, "orders.order.manage", scope)).isTrue();
        assertThat(service.hasPermission(user, "kitchen.manage", scope)).isFalse();
        service.require(user, "orders.order.manage", scope);
    }

    @Test
    void deniesAndAuditsOrderManagementForAnotherKitchen() {
        UUID allowedKitchenId = UUID.randomUUID();
        UUID requestedKitchenId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("orders.order.manage"),
                Set.of(ResolvedScope.of(ScopeType.KITCHEN, allowedKitchenId)));
        RequiredScope requestedScope = RequiredScope.kitchen(requestedKitchenId);
        PermissionService service = service();

        assertThat(service.hasPermission(
                user, "orders.order.manage", requestedScope)).isFalse();
        assertThatThrownBy(() -> service.require(
                user, "orders.order.manage", requestedScope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: orders.order.manage");

        verify(auditService).recordPermissionDenied(
                user, "orders.order.manage", requestedScope);
    }

    @Test
    void orderPermissionDoesNotGrantKitchenConfigurationAccess() {
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("orders.order.read", "orders.order.manage"),
                Set.of(ResolvedScope.of(ScopeType.KITCHEN, kitchenId)));
        RequiredScope scope = RequiredScope.kitchen(kitchenId);

        assertThat(service().hasPermission(user, "kitchen.read", scope)).isFalse();
        assertThat(service().hasPermission(user, "kitchen.manage", scope)).isFalse();
    }

    @Test
    void kitchenPermissionDoesNotGrantOrderAccess() {
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("kitchen.read", "kitchen.manage"),
                Set.of(ResolvedScope.of(ScopeType.KITCHEN, kitchenId)));
        RequiredScope scope = RequiredScope.kitchen(kitchenId);

        assertThat(service().hasPermission(user, "orders.order.read", scope)).isFalse();
        assertThat(service().hasPermission(user, "orders.order.manage", scope)).isFalse();
    }

    @Test
    void outletScopeDoesNotSatisfyKitchenScopeWithSameResourceId() {
        UUID sharedId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("kitchen.read"),
                Set.of(ResolvedScope.of(ScopeType.OUTLET, sharedId)));

        assertThat(service().hasPermission(user, "kitchen.read", RequiredScope.kitchen(sharedId))).isFalse();
    }

    @Test
    void brandScopeDoesNotImplicitlyGrantKitchenScope() {
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("kitchen.read"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, UUID.randomUUID())));

        assertThat(service().hasPermission(user, "kitchen.read", RequiredScope.kitchen(kitchenId))).isFalse();
    }

    @Test
    void legalEntityScopeDoesNotImplicitlyGrantKitchenScope() {
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("kitchen.read"),
                Set.of(ResolvedScope.of(ScopeType.LEGAL_ENTITY, UUID.randomUUID())));

        assertThat(service().hasPermission(user, "kitchen.read", RequiredScope.kitchen(kitchenId))).isFalse();
    }

    @Test
    void kitchenScopeWithoutRequiredPermissionIsDeniedAndAudited() {
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("kitchen.read"),
                Set.of(ResolvedScope.of(ScopeType.KITCHEN, kitchenId)));
        RequiredScope scope = RequiredScope.kitchen(kitchenId);
        PermissionService service = service();

        assertThatThrownBy(() -> service.require(user, "kitchen.manage", scope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: kitchen.manage");

        verify(auditService).recordPermissionDenied(user, "kitchen.manage", scope);
    }

    @Test
    void companyScopeDoesNotImplicitlyGrantKitchenScope() {
        UUID companyId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(), companyId, "oidc-subject", Set.of("kitchen.read"), Set.of());

        assertThat(service().hasPermission(user, "kitchen.read", RequiredScope.kitchen(kitchenId))).isFalse();
    }

    @Test
    void sharedKitchenRequiresItsOwnScopeRatherThanOneLinkedBrandScope() {
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("kitchen.read"),
                Set.of(
                        ResolvedScope.of(ScopeType.BRAND, UUID.randomUUID()),
                        ResolvedScope.of(ScopeType.KITCHEN, kitchenId)));

        assertThat(service().hasPermission(user, "kitchen.read", RequiredScope.kitchen(kitchenId))).isTrue();
    }

    @Test
    void ceoBroadAccessAllowsKitchenScopeAndIsAudited() {
        UUID kitchenId = UUID.randomUUID();
        CurrentUser ceo = user(Set.of("ikal.ceo", "kitchen.read"), Set.of());
        RequiredScope scope = RequiredScope.kitchen(kitchenId);
        PermissionService service = service();

        service.require(ceo, "kitchen.read", scope);

        verify(auditService).recordCeoBroadAccess(ceo, "kitchen.read", scope);
        verify(auditService, never()).recordPermissionDenied(ceo, "kitchen.read", scope);
    }

    @Test
    void explicitKitchenScopeForCeoDoesNotRecordBroadAccess() {
        UUID kitchenId = UUID.randomUUID();
        CurrentUser ceo = user(
                Set.of("ikal.ceo", "kitchen.read"),
                Set.of(ResolvedScope.of(ScopeType.KITCHEN, kitchenId)));
        RequiredScope scope = RequiredScope.kitchen(kitchenId);

        service().require(ceo, "kitchen.read", scope);

        verify(auditService, never()).recordCeoBroadAccess(ceo, "kitchen.read", scope);
    }

    private PermissionService service() {
        return new PermissionService(queryService, auditService);
    }

    private static CurrentUser user(Set<String> permissions, Set<ResolvedScope> scopes) {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "oidc-subject", permissions, scopes);
    }
}
