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
class BrandAccessPolicyTest {

    @Mock
    private UserPermissionQueryService queryService;

    @Mock
    private AuditService auditService;

    @Test
    void grantsExactBrandScopeWhenPermissionIsPresent() {
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("brand.read"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, brandId)));
        RequiredScope scope = RequiredScope.brand(brandId);
        PermissionService service = service();

        assertThat(service.hasPermission(user, "brand.read", scope)).isTrue();
        service.require(user, "brand.read", scope);

        verify(auditService, never()).recordPermissionDenied(user, "brand.read", scope);
    }

    @Test
    void grantsExactBrandManageScopeWhenPermissionIsPresent() {
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("brand.manage"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, brandId)));
        RequiredScope scope = RequiredScope.brand(brandId);
        PermissionService service = service();

        assertThat(service.hasPermission(user, "brand.manage", scope)).isTrue();
        service.require(user, "brand.manage", scope);

        verify(auditService, never()).recordPermissionDenied(user, "brand.manage", scope);
    }

    @Test
    void deniesCrossBrandAccessAndAuditsTheAttempt() {
        CurrentUser user = user(
                Set.of("brand.read"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, UUID.randomUUID())));
        RequiredScope requestedScope = RequiredScope.brand(UUID.randomUUID());
        PermissionService service = service();

        assertThat(service.hasPermission(user, "brand.read", requestedScope)).isFalse();
        assertThatThrownBy(() -> service.require(user, "brand.read", requestedScope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: brand.read");

        verify(auditService).recordPermissionDenied(user, "brand.read", requestedScope);
    }

    @Test
    void brandScopeDoesNotReplaceTheRequiredPermission() {
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("brand.read"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, brandId)));

        assertThat(service().hasPermission(user, "complaint.reply", RequiredScope.brand(brandId))).isFalse();
    }

    @Test
    void outletScopeDoesNotSatisfyBrandScopeWithSameResourceId() {
        UUID sharedId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("brand.read"),
                Set.of(ResolvedScope.of(ScopeType.OUTLET, sharedId)));

        assertThat(service().hasPermission(user, "brand.read", RequiredScope.brand(sharedId))).isFalse();
    }

    @Test
    void legalEntityScopeDoesNotImplicitlyGrantBrandScope() {
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("brand.read"),
                Set.of(ResolvedScope.of(ScopeType.LEGAL_ENTITY, UUID.randomUUID())));

        assertThat(service().hasPermission(
                        user,
                        "brand.read",
                        RequiredScope.brand(brandId)))
                .isFalse();
    }

    @Test
    void kitchenScopeDoesNotSatisfyBrandScopeWithSameResourceId() {
        UUID sharedId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("brand.read"),
                Set.of(ResolvedScope.of(ScopeType.KITCHEN, sharedId)));

        assertThat(service().hasPermission(user, "brand.read", RequiredScope.brand(sharedId))).isFalse();
    }

    @Test
    void brandScopeWithoutRequiredPermissionIsDeniedAndAudited() {
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(
                Set.of("brand.read"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, brandId)));
        RequiredScope scope = RequiredScope.brand(brandId);
        PermissionService service = service();

        assertThatThrownBy(() -> service.require(user, "brand.manage", scope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: brand.manage");

        verify(auditService).recordPermissionDenied(user, "brand.manage", scope);
    }

    @Test
    void companyScopedGrantMustBeCheckedAsCompanyScopeNotImplicitBrandScope() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(),
                companyId,
                "oidc-subject",
                Set.of("brand.read"),
                Set.of(ResolvedScope.of(ScopeType.IKAL_COMPANY, companyId)));
        PermissionService service = service();

        assertThat(service.hasPermission(user, "brand.read", RequiredScope.ikalCompany(companyId))).isTrue();
        assertThat(service.hasPermission(user, "brand.read", RequiredScope.brand(brandId))).isFalse();
    }

    @Test
    void ceoBroadAccessAllowsBrandScopeAndIsAudited() {
        UUID brandId = UUID.randomUUID();
        CurrentUser ceo = user(Set.of("ikal.ceo", "brand.read"), Set.of());
        RequiredScope scope = RequiredScope.brand(brandId);
        PermissionService service = service();

        service.require(ceo, "brand.read", scope);

        verify(auditService).recordCeoBroadAccess(ceo, "brand.read", scope);
        verify(auditService, never()).recordPermissionDenied(ceo, "brand.read", scope);
    }

    @Test
    void explicitBrandScopeForCeoDoesNotRecordBroadAccess() {
        UUID brandId = UUID.randomUUID();
        CurrentUser ceo = user(
                Set.of("ikal.ceo", "brand.read"),
                Set.of(ResolvedScope.of(ScopeType.BRAND, brandId)));
        RequiredScope scope = RequiredScope.brand(brandId);

        service().require(ceo, "brand.read", scope);

        verify(auditService, never()).recordCeoBroadAccess(ceo, "brand.read", scope);
    }

    private PermissionService service() {
        return new PermissionService(queryService, auditService);
    }

    private static CurrentUser user(Set<String> permissions, Set<ResolvedScope> scopes) {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "oidc-subject", permissions, scopes);
    }
}
