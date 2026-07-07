package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class ResolvedScopeTest {

    @Test
    void createsResolvedScopeForEffectiveUserAccess() {
        UUID brandId = UUID.randomUUID();

        ResolvedScope scope = ResolvedScope.of(ScopeType.BRAND, brandId);

        assertThat(scope.type()).isEqualTo(ScopeType.BRAND);
        assertThat(scope.resourceId()).isEqualTo(brandId);
    }

    @Test
    void matchesScopeTypeAndResourceId() {
        UUID outletId = UUID.randomUUID();
        ResolvedScope scope = new ResolvedScope(ScopeType.OUTLET, outletId);

        assertThat(scope.matches(ScopeType.OUTLET, outletId)).isTrue();
        assertThat(scope.matches(ScopeType.BRAND, outletId)).isFalse();
        assertThat(scope.matches(ScopeType.OUTLET, UUID.randomUUID())).isFalse();
    }

    @Test
    void convertsToRequiredAndSelectedScopeShapes() {
        UUID kitchenId = UUID.randomUUID();
        ResolvedScope scope = new ResolvedScope(ScopeType.KITCHEN, kitchenId);

        assertThat(scope.toScope()).isEqualTo(new Scope(ScopeType.KITCHEN, kitchenId));
        assertThat(scope.toRequiredScope()).isEqualTo(new RequiredScope(ScopeType.KITCHEN, kitchenId));
    }

    @Test
    void requiresTypeAndResourceId() {
        UUID resourceId = UUID.randomUUID();

        assertThatThrownBy(() -> new ResolvedScope(null, resourceId))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("type is required");
        assertThatThrownBy(() -> new ResolvedScope(ScopeType.BRAND, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("resourceId is required");
    }
}
