package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RequiredScopeTest {

    @Test
    void createsRequiredScopeForSpecificScopeTypeAndResource() {
        UUID brandId = UUID.randomUUID();

        RequiredScope scope = RequiredScope.of(ScopeType.BRAND, brandId);

        assertThat(scope.type()).isEqualTo(ScopeType.BRAND);
        assertThat(scope.resourceId()).isEqualTo(brandId);
        assertThat(scope.toScope()).isEqualTo(new Scope(ScopeType.BRAND, brandId));
        assertThat(scope.toResolvedScope()).isEqualTo(new ResolvedScope(ScopeType.BRAND, brandId));
    }

    @Test
    void providesKnowledgeBaseScopeFactoryMethods() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID appUserId = UUID.randomUUID();

        assertThat(RequiredScope.ikalCompany(companyId))
                .isEqualTo(new RequiredScope(ScopeType.IKAL_COMPANY, companyId));
        assertThat(RequiredScope.legalEntity(legalEntityId))
                .isEqualTo(new RequiredScope(ScopeType.LEGAL_ENTITY, legalEntityId));
        assertThat(RequiredScope.brand(brandId))
                .isEqualTo(new RequiredScope(ScopeType.BRAND, brandId));
        assertThat(RequiredScope.outlet(outletId))
                .isEqualTo(new RequiredScope(ScopeType.OUTLET, outletId));
        assertThat(RequiredScope.kitchen(kitchenId))
                .isEqualTo(new RequiredScope(ScopeType.KITCHEN, kitchenId));
        assertThat(RequiredScope.self(appUserId))
                .isEqualTo(new RequiredScope(ScopeType.SELF, appUserId));
    }

    @Test
    void checksWhetherCurrentUserHasRequiredScope() {
        UUID companyId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(),
                companyId,
                "oidc-subject",
                Set.of("orders.order.read"),
                Set.of(new ResolvedScope(ScopeType.OUTLET, outletId)));

        assertThat(RequiredScope.outlet(outletId).isSatisfiedBy(user)).isTrue();
        assertThat(RequiredScope.brand(UUID.randomUUID()).isSatisfiedBy(user)).isFalse();
        assertThat(RequiredScope.outlet(outletId).isSatisfiedBy(null)).isFalse();
    }

    @Test
    void rejectsMismatchedScopeTypeAndResourceId() {
        UUID outletId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "oidc-subject",
                Set.of("orders.order.read"),
                Set.of(new ResolvedScope(ScopeType.OUTLET, outletId)));

        assertThat(RequiredScope.outlet(UUID.randomUUID()).isSatisfiedBy(user)).isFalse();
        assertThat(RequiredScope.brand(outletId).isSatisfiedBy(user)).isFalse();
        assertThat(RequiredScope.brand(brandId).isSatisfiedBy(user)).isFalse();
    }

    @Test
    void rejectsDifferentIkalCompanyScope() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(),
                companyId,
                "oidc-subject",
                Set.of("security.user.read"),
                Set.of());

        assertThat(RequiredScope.ikalCompany(companyId).isSatisfiedBy(user)).isTrue();
        assertThat(RequiredScope.ikalCompany(UUID.randomUUID()).isSatisfiedBy(user)).isFalse();
    }

    @Test
    void ceoSatisfiesAnyBusinessScope() {
        CurrentUser ceo = new CurrentUser(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "ceo-subject",
                Set.of("ikal.ceo"),
                Set.of());

        assertThat(RequiredScope.legalEntity(UUID.randomUUID()).isSatisfiedBy(ceo)).isTrue();
        assertThat(RequiredScope.brand(UUID.randomUUID()).isSatisfiedBy(ceo)).isTrue();
        assertThat(RequiredScope.outlet(UUID.randomUUID()).isSatisfiedBy(ceo)).isTrue();
        assertThat(RequiredScope.kitchen(UUID.randomUUID()).isSatisfiedBy(ceo)).isTrue();
    }

    @Test
    void requiresScopeTypeAndResourceId() {
        UUID resourceId = UUID.randomUUID();

        assertThatThrownBy(() -> new RequiredScope(null, resourceId))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("type is required");
        assertThatThrownBy(() -> new RequiredScope(ScopeType.BRAND, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("resourceId is required");
    }
}
