package com.edrak.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CurrentUserTest {

    @Test
    void hasPermissionChecksEffectivePermissionCodes() {
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(),
                "oidc-subject",
                "user@example.com",
                Set.of("orders.order.read"),
                Set.of()
        );

        assertThat(user.hasPermission("orders.order.read")).isTrue();
        assertThat(user.hasPermission("orders.order.create")).isFalse();
    }

    @Test
    void hasScopeChecksScopeTypeAndResourceId() {
        UUID brandId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(),
                "oidc-subject",
                "user@example.com",
                Set.of(),
                Set.of(new Scope(ScopeType.BRAND, brandId))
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
                "oidc-subject",
                "user@example.com",
                Set.of(),
                Set.of(
                        new Scope(ScopeType.LEGAL_ENTITY, legalEntityId),
                        new Scope(ScopeType.BRAND, brandId),
                        new Scope(ScopeType.OUTLET, outletId),
                        new Scope(ScopeType.KITCHEN, kitchenId)
                )
        );

        assertThat(user.allowedLegalEntityIds()).containsExactly(legalEntityId);
        assertThat(user.allowedBrandIds()).containsExactly(brandId);
        assertThat(user.allowedOutletIds()).containsExactly(outletId);
        assertThat(user.allowedKitchenIds()).containsExactly(kitchenId);
    }

    @Test
    void nullPermissionAndScopeSetsBecomeEmptySets() {
        CurrentUser user = new CurrentUser(UUID.randomUUID(), "oidc-subject", "user@example.com", null, null);

        assertThat(user.permissions()).isEmpty();
        assertThat(user.scopes()).isEmpty();
        assertThat(user.hasPermission("anything")).isFalse();
    }

    @Test
    void permissionAndScopeSetsAreDefensivelyCopied() {
        Set<String> permissions = new HashSet<>();
        permissions.add("orders.order.read");
        Set<Scope> scopes = new HashSet<>();
        scopes.add(new Scope(ScopeType.BRAND, UUID.randomUUID()));

        CurrentUser user = new CurrentUser(UUID.randomUUID(), "oidc-subject", "user@example.com", permissions, scopes);

        permissions.clear();
        scopes.clear();

        assertThat(user.permissions()).containsExactly("orders.order.read");
        assertThat(user.scopes()).hasSize(1);
        assertThatThrownBy(() -> user.permissions().add("orders.order.create"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void privilegedHelpersUseDedicatedPermissionCodes() {
        CurrentUser ceo = new CurrentUser(UUID.randomUUID(), "ceo", "ceo@example.com", Set.of("edrak.ceo"), Set.of());
        CurrentUser systemAdmin = new CurrentUser(UUID.randomUUID(), "admin", "admin@example.com", Set.of("system.admin"), Set.of());

        assertThat(ceo.isCeo()).isTrue();
        assertThat(ceo.isSystemAdmin()).isFalse();
        assertThat(systemAdmin.isSystemAdmin()).isTrue();
        assertThat(systemAdmin.isCeo()).isFalse();
    }
}
