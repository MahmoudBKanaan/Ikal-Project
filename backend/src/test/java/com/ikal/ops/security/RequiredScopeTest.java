package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class RequiredScopeTest {

    @ParameterizedTest
    @EnumSource(ScopeType.class)
    void grantsOnlyAnExactTypeAndResourceAcrossAllEightScopeTypes(ScopeType type) {
        UUID resourceId = UUID.randomUUID();
        UUID companyId = type == ScopeType.IKAL_COMPANY ? resourceId : UUID.randomUUID();
        UUID userId = type == ScopeType.SELF ? resourceId : UUID.randomUUID();
        Set<ResolvedScope> assigned = type == ScopeType.IKAL_COMPANY || type == ScopeType.SELF
                ? Set.of()
                : Set.of(ResolvedScope.of(type, resourceId));
        CurrentUser user = new CurrentUser(userId, companyId, "oidc-subject", Set.of(), assigned);

        assertThat(RequiredScope.of(type, resourceId).isSatisfiedBy(user)).isTrue();
        assertThat(RequiredScope.of(type, UUID.randomUUID()).isSatisfiedBy(user)).isFalse();
    }

    @ParameterizedTest
    @MethodSource("parentDescendantCombinations")
    void parentScopeNeverImplicitlyGrantsADescendant(
            ScopeType parentType, ScopeType descendantType) {
        UUID parentId = UUID.randomUUID();
        UUID descendantId = UUID.randomUUID();
        UUID companyId = parentType == ScopeType.IKAL_COMPANY ? parentId : UUID.randomUUID();
        Set<ResolvedScope> assigned = parentType == ScopeType.IKAL_COMPANY
                ? Set.of()
                : Set.of(ResolvedScope.of(parentType, parentId));
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(), companyId, "oidc-subject", Set.of(), assigned);

        assertThat(RequiredScope.of(parentType, parentId).isSatisfiedBy(user)).isTrue();
        assertThat(RequiredScope.of(descendantType, descendantId).isSatisfiedBy(user)).isFalse();
    }

    private static Stream<Arguments> parentDescendantCombinations() {
        return Stream.of(
                Arguments.of(ScopeType.IKAL_COMPANY, ScopeType.LEGAL_ENTITY),
                Arguments.of(ScopeType.IKAL_COMPANY, ScopeType.BRAND),
                Arguments.of(ScopeType.LEGAL_ENTITY, ScopeType.BRAND),
                Arguments.of(ScopeType.LEGAL_ENTITY, ScopeType.DEPARTMENT),
                Arguments.of(ScopeType.BRAND, ScopeType.OUTLET),
                Arguments.of(ScopeType.BRAND, ScopeType.KITCHEN),
                Arguments.of(ScopeType.BRAND, ScopeType.SALES_CHANNEL),
                Arguments.of(ScopeType.OUTLET, ScopeType.KITCHEN));
    }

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
