package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CurrentUserTest {

    @Test
    void carriesKnowledgeBasePrincipalFieldsAndChecksEffectivePermissionCodes() {
        UUID userId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();

        CurrentUser user = new CurrentUser(
                userId,
                companyId,
                "oidc-subject",
                Set.of("orders.order.read"),
                Set.of()
        );

        assertThat(user.userId()).isEqualTo(userId);
        assertThat(user.ikalCompanyId()).isEqualTo(companyId);
        assertThat(user.subject()).isEqualTo("oidc-subject");
        assertThat(user.hasPermission("orders.order.read")).isTrue();
        assertThat(user.hasPermission("orders.order.create")).isFalse();
    }

    @Test
    void hasScopeChecksScopeTypeAndResourceId() {
        UUID brandId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "oidc-subject",
                Set.of(),
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId))
        );

        assertThat(user.hasScope(ScopeType.BRAND, brandId)).isTrue();
        assertThat(user.hasScope(ScopeType.LEGAL_ENTITY, brandId)).isFalse();
        assertThat(user.hasScope(ScopeType.BRAND, UUID.randomUUID())).isFalse();
    }

    @Test
    void allowedScopeIdsReturnOnlyIdsForRequestedScopeTypes() {
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "oidc-subject",
                Set.of(),
                Set.of(
                        new ResolvedScope(ScopeType.LEGAL_ENTITY, legalEntityId),
                        new ResolvedScope(ScopeType.BRAND, brandId),
                        new ResolvedScope(ScopeType.OUTLET, outletId),
                        new ResolvedScope(ScopeType.KITCHEN, kitchenId)
                )
        );

        assertThat(user.allowedLegalEntityIds()).containsExactly(legalEntityId);
        assertThat(user.allowedBrandIds()).containsExactly(brandId);
        assertThat(user.allowedOutletIds()).containsExactly(outletId);
        assertThat(user.allowedKitchenIds()).containsExactly(kitchenId);
    }

    @Test
    void nullPermissionAndScopeSetsBecomeEmptySets() {
        CurrentUser user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "oidc-subject", null, null);

        assertThat(user.permissions()).isEmpty();
        assertThat(user.scopes()).isEmpty();
        assertThat(user.hasPermission("anything")).isFalse();
    }

    @Test
    void permissionAndScopeSetsAreDefensivelyCopied() {
        Set<String> permissions = new HashSet<>();
        permissions.add("orders.order.read");
        Set<ResolvedScope> scopes = new HashSet<>();
        scopes.add(new ResolvedScope(ScopeType.BRAND, UUID.randomUUID()));

        CurrentUser user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "oidc-subject", permissions, scopes);

        permissions.clear();
        scopes.clear();

        assertThat(user.permissions()).containsExactly("orders.order.read");
        assertThat(user.scopes()).hasSize(1);
        assertThatThrownBy(() -> user.permissions().add("orders.order.create"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void privilegedHelpersUseDedicatedPermissionCodes() {
        CurrentUser ceo = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "ceo", Set.of("ikal.ceo"), Set.of());
        CurrentUser systemAdmin = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "admin", Set.of("system.admin"), Set.of());

        assertThat(ceo.isCeo()).isTrue();
        assertThat(ceo.isSystemAdmin()).isFalse();
        assertThat(systemAdmin.isSystemAdmin()).isTrue();
        assertThat(systemAdmin.isCeo()).isFalse();
    }

    @Test
    void ceoHasAllBusinessScopesAcrossIkal() {
        CurrentUser ceo = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "ceo", Set.of("ikal.ceo"), Set.of());

        assertThat(ceo.hasScope(ScopeType.LEGAL_ENTITY, UUID.randomUUID())).isTrue();
        assertThat(ceo.hasScope(ScopeType.BRAND, UUID.randomUUID())).isTrue();
        assertThat(ceo.hasScope(ScopeType.OUTLET, UUID.randomUUID())).isTrue();
        assertThat(ceo.hasScope(ScopeType.KITCHEN, UUID.randomUUID())).isTrue();
    }

    @Test
    void systemAdminMarkerDoesNotImplySensitivePermissionsOrCeoScopeBypass() {
        UUID companyId = UUID.randomUUID();
        CurrentUser systemAdmin = new CurrentUser(
                UUID.randomUUID(), companyId, "admin", Set.of("system.admin"), Set.of());

        assertThat(systemAdmin.hasPermission("hr.employee.sensitive")).isFalse();
        assertThat(systemAdmin.hasPermission("legal_entity.certificate.manage")).isFalse();
        assertThat(systemAdmin.hasPermission("accounting.credit_note.approve")).isFalse();
        assertThat(systemAdmin.hasPermission("orders.order.refund")).isFalse();
        assertThat(systemAdmin.hasPermission("payroll.run.approve")).isFalse();
        assertThat(systemAdmin.hasScope(ScopeType.BRAND, UUID.randomUUID())).isFalse();
        assertThat(systemAdmin.hasScope(ScopeType.IKAL_COMPANY, companyId)).isFalse();
    }

    @Test
    void tenantIdDoesNotGrantCompanyScopeButPersistedExactScopeDoes() {
        UUID companyId = UUID.randomUUID();
        CurrentUser tenantOnly = new CurrentUser(
                UUID.randomUUID(), companyId, "tenant-only",
                Set.of("security.user.manage"), Set.of());
        CurrentUser explicitlyScoped = new CurrentUser(
                UUID.randomUUID(), companyId, "explicitly-scoped",
                Set.of("security.user.manage"),
                Set.of(new ResolvedScope(ScopeType.IKAL_COMPANY, companyId)));

        assertThat(tenantOnly.hasScope(ScopeType.IKAL_COMPANY, companyId)).isFalse();
        assertThat(explicitlyScoped.hasScope(ScopeType.IKAL_COMPANY, companyId)).isTrue();
    }

    @Test
    void requiresPrincipalIdentityFields() {
        UUID userId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();

        assertThatThrownBy(() -> new CurrentUser(null, companyId, "subject", Set.of(), Set.of()))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("userId is required");
        assertThatThrownBy(() -> new CurrentUser(userId, null, "subject", Set.of(), Set.of()))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("ikalCompanyId is required");
        assertThatThrownBy(() -> new CurrentUser(userId, companyId, null, Set.of(), Set.of()))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("subject is required");
    }
}
