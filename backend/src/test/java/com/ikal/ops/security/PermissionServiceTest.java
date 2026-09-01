package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class PermissionServiceTest {

    @Mock
    private UserPermissionQueryService queryService;

    @Mock
    private AuditService auditService;

    @Test
    void grantsPermissionWhenUserHasPermissionAndRequiredScope() {
        UUID outletId = UUID.randomUUID();
        CurrentUser user = userWith(Set.of("orders.order.read"), Set.of(ResolvedScope.of(ScopeType.OUTLET, outletId)));
        PermissionService service = new PermissionService(queryService, auditService);

        assertThat(service.hasPermission(user, "orders.order.read", RequiredScope.outlet(outletId))).isTrue();

        service.require(user, "orders.order.read", RequiredScope.outlet(outletId));

        verify(auditService, never()).recordPermissionDenied(user, "orders.order.read", RequiredScope.outlet(outletId));
    }

    @Test
    void deniesTenantOnlyUserWithManagementPermissionWithoutExplicitCompanyScope() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(),
                companyId,
                "oidc-subject",
                Set.of("security.user.manage"),
                Set.of());
        PermissionService service = new PermissionService(queryService, auditService);

        RequiredScope required = RequiredScope.ikalCompany(companyId);
        assertThat(service.hasPermission(user, "security.user.manage", required)).isFalse();
        assertThatThrownBy(() -> service.require(user, "security.user.manage", required))
                .isInstanceOf(AccessDeniedException.class);
        verify(auditService).recordPermissionDenied(user, "security.user.manage", required);
    }

    @Test
    void auditsAccessGrantedThroughCeoBroadScope() {
        UUID brandId = UUID.randomUUID();
        CurrentUser ceo = userWith(Set.of("ikal.ceo", "brand.read"), Set.of());
        RequiredScope scope = RequiredScope.brand(brandId);
        PermissionService service = new PermissionService(queryService, auditService);

        service.require(ceo, "brand.read", scope);

        verify(auditService).recordCeoBroadAccess(ceo, "brand.read", scope);
        verify(auditService, never()).recordPermissionDenied(ceo, "brand.read", scope);
    }

    @Test
    void doesNotRecordBroadAccessWhenCeoHasExplicitScope() {
        UUID brandId = UUID.randomUUID();
        CurrentUser ceo = userWith(
                Set.of("ikal.ceo", "brand.read"), Set.of(ResolvedScope.of(ScopeType.BRAND, brandId)));
        RequiredScope scope = RequiredScope.brand(brandId);
        PermissionService service = new PermissionService(queryService, auditService);

        service.require(ceo, "brand.read", scope);

        verify(auditService, never()).recordCeoBroadAccess(ceo, "brand.read", scope);
    }

    @Test
    void requireAnyAuditsThePermissionThatGrantedCeoBroadAccess() {
        UUID outletId = UUID.randomUUID();
        CurrentUser ceo = userWith(Set.of("ikal.ceo", "orders.order.read"), Set.of());
        RequiredScope scope = RequiredScope.outlet(outletId);
        PermissionService service = new PermissionService(queryService, auditService);

        service.requireAny(ceo, List.of("orders.order.manage", "orders.order.read"), scope);

        verify(auditService).recordCeoBroadAccess(ceo, "orders.order.read", scope);
    }

    @Test
    void deniesAndAuditsMissingPermission() {
        UUID outletId = UUID.randomUUID();
        CurrentUser user = userWith(Set.of("orders.order.read"), Set.of(ResolvedScope.of(ScopeType.OUTLET, outletId)));
        RequiredScope scope = RequiredScope.outlet(outletId);
        PermissionService service = new PermissionService(queryService, auditService);

        assertThatThrownBy(() -> service.require(user, "orders.order.create", scope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: orders.order.create");

        verify(auditService).recordPermissionDenied(user, "orders.order.create", scope);
    }

    @Test
    void deniesAndAuditsMissingScope() {
        CurrentUser user = userWith(Set.of("orders.order.read"), Set.of());
        RequiredScope scope = RequiredScope.outlet(UUID.randomUUID());
        PermissionService service = new PermissionService(queryService, auditService);

        assertThat(service.hasPermission(user, "orders.order.read", scope)).isFalse();
        assertThatThrownBy(() -> service.require(user, "orders.order.read", scope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: orders.order.read");

        verify(auditService).recordPermissionDenied(user, "orders.order.read", scope);
    }

    @Test
    void deniesAndAuditsWhenPermissionMatchesButScopeResourceDiffers() {
        UUID assignedOutletId = UUID.randomUUID();
        UUID requestedOutletId = UUID.randomUUID();
        CurrentUser user = userWith(
                Set.of("orders.order.read"),
                Set.of(ResolvedScope.of(ScopeType.OUTLET, assignedOutletId)));
        RequiredScope requestedScope = RequiredScope.outlet(requestedOutletId);
        PermissionService service = new PermissionService(queryService, auditService);

        assertThat(service.hasPermission(user, "orders.order.read", requestedScope)).isFalse();
        assertThatThrownBy(() -> service.require(user, "orders.order.read", requestedScope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: orders.order.read");

        verify(auditService).recordPermissionDenied(user, "orders.order.read", requestedScope);
    }

    @Test
    void deniesAndAuditsWhenPermissionMatchesButScopeTypeDiffers() {
        UUID sharedResourceId = UUID.randomUUID();
        CurrentUser user = userWith(
                Set.of("analytics.brand.read"),
                Set.of(ResolvedScope.of(ScopeType.OUTLET, sharedResourceId)));
        RequiredScope requestedScope = RequiredScope.brand(sharedResourceId);
        PermissionService service = new PermissionService(queryService, auditService);

        assertThat(service.hasPermission(user, "analytics.brand.read", requestedScope)).isFalse();
        assertThatThrownBy(() -> service.require(user, "analytics.brand.read", requestedScope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: analytics.brand.read");

        verify(auditService).recordPermissionDenied(user, "analytics.brand.read", requestedScope);
    }

    @Test
    void deniesAndAuditsWhenPermissionMatchesButCompanyScopeDiffers() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(),
                companyId,
                "oidc-subject",
                Set.of("security.user.read"),
                Set.of());
        RequiredScope requestedScope = RequiredScope.ikalCompany(UUID.randomUUID());
        PermissionService service = new PermissionService(queryService, auditService);

        assertThat(service.hasPermission(user, "security.user.read", requestedScope)).isFalse();
        assertThatThrownBy(() -> service.require(user, "security.user.read", requestedScope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: security.user.read");

        verify(auditService).recordPermissionDenied(user, "security.user.read", requestedScope);
    }

    @Test
    void requireAnyAcceptsAnyMatchingPermissionWithScope() {
        UUID brandId = UUID.randomUUID();
        CurrentUser user = userWith(
                Set.of("brand.read"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, brandId)));
        PermissionService service = new PermissionService(queryService, auditService);

        service.requireAny(user, List.of("brand.manage", "brand.read"), RequiredScope.brand(brandId));

        verify(auditService, never()).recordPermissionDenied(user, "brand.manage,brand.read", RequiredScope.brand(brandId));
    }

    @Test
    void requireAnyDeniesAndAuditsWhenNoPermissionMatches() {
        UUID brandId = UUID.randomUUID();
        CurrentUser user = userWith(
                Set.of("brand.read"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, brandId)));
        PermissionService service = new PermissionService(queryService, auditService);
        RequiredScope scope = RequiredScope.brand(brandId);

        assertThatThrownBy(() -> service.requireAny(user, List.of("brand.manage", "brand.delete"), scope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing any permission: brand.manage,brand.delete");

        verify(auditService).recordPermissionDenied(user, "brand.manage,brand.delete", scope);
    }

    @Test
    void requireAnyDeniesAndAuditsWhenOnlyScopeFails() {
        UUID assignedBrandId = UUID.randomUUID();
        UUID requestedBrandId = UUID.randomUUID();
        CurrentUser user = userWith(
                Set.of("brand.manage"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, assignedBrandId)));
        PermissionService service = new PermissionService(queryService, auditService);
        RequiredScope requestedScope = RequiredScope.brand(requestedBrandId);

        assertThatThrownBy(() -> service.requireAny(user, List.of("brand.manage", "brand.read"), requestedScope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing any permission: brand.manage,brand.read");

        verify(auditService).recordPermissionDenied(user, "brand.manage,brand.read", requestedScope);
    }

    @Test
    void deniesAndAuditsWhenUserIsMissing() {
        RequiredScope scope = RequiredScope.ikalCompany(UUID.randomUUID());
        PermissionService service = new PermissionService(queryService, auditService);

        assertThatThrownBy(() -> service.require(null, "security.user.manage", scope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: security.user.manage");

        verify(auditService).recordPermissionDenied(null, "security.user.manage", scope);
    }

    @Test
    void requireAnyDeniesAndAuditsWhenScopeIsMissing() {
        CurrentUser user = userWith(Set.of("brand.manage"), Set.of());
        PermissionService service = new PermissionService(queryService, auditService);

        assertThatThrownBy(() -> service.requireAny(user, List.of("brand.manage"), null))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing any permission: brand.manage");

        verify(auditService).recordPermissionDenied(user, "brand.manage", null);
    }

    @Test
    void delegatesEffectivePermissionsAndResolvedScopesToQueryService() {
        UUID userId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        Set<String> permissions = Set.of("kitchen.ticket.read");
        Set<ResolvedScope> scopes = Set.of(ResolvedScope.of(ScopeType.KITCHEN, kitchenId));
        PermissionService service = new PermissionService(queryService, auditService);

        when(queryService.getEffectivePermissions(userId)).thenReturn(permissions);
        when(queryService.getResolvedScopes(userId)).thenReturn(scopes);

        assertThat(service.getEffectivePermissions(userId)).isEqualTo(permissions);
        assertThat(service.getResolvedScopes(userId)).isEqualTo(scopes);
    }

    private static CurrentUser userWith(Set<String> permissions, Set<ResolvedScope> scopes) {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "oidc-subject", permissions, scopes);
    }
}
