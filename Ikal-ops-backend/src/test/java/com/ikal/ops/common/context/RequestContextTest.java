package com.ikal.ops.common.context;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.Scope;
import com.ikal.ops.security.ScopeType;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RequestContextTest {

    @Test
    void anonymousContextRequiresRequestIdAndDefaultsLocale() {
        UUID requestId = UUID.randomUUID();

        RequestContext context = RequestContext.anonymous(requestId, " ");

        assertThat(context.requestId()).isEqualTo(requestId);
        assertThat(context.locale()).isEqualTo(ApiMeta.DEFAULT_LOCALE);
        assertThat(context.isAuthenticated()).isFalse();
        assertThat(context.authenticatedUser()).isEmpty();
    }

    @Test
    void contextNormalizesLocale() {
        RequestContext context = RequestContext.anonymous(UUID.randomUUID(), " AR ");

        assertThat(context.locale()).isEqualTo("ar");
    }

    @Test
    void requestIdIsRequired() {
        assertThatThrownBy(() -> RequestContext.anonymous(null, "en"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("requestId is required");
    }

    @Test
    void forUserCarriesAuthenticatedPrincipalAndDelegatesPermissions() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(),
                companyId,
                "oidc-subject",
                Set.of("orders.order.read"),
                Set.of()
        );

        RequestContext context = RequestContext.forUser(UUID.randomUUID(), "en", user);

        assertThat(context.isAuthenticated()).isTrue();
        assertThat(context.authenticatedUser()).contains(user);
        assertThat(context.ikalCompanyId()).isEqualTo(companyId);
        assertThat(context.hasPermission("orders.order.read")).isTrue();
        assertThat(context.hasPermission("orders.order.write")).isFalse();
    }

    @Test
    void withMethodsReturnNewContextWithSelectedScopes() {
        UUID requestId = UUID.randomUUID();
        UUID ikalCompanyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();

        RequestContext original = RequestContext.anonymous(requestId, "en");
        RequestContext context = original
                .withIkalCompany(ikalCompanyId)
                .withLegalEntity(legalEntityId)
                .withBrand(brandId)
                .withOutlet(outletId)
                .withKitchen(kitchenId);

        assertThat(original.ikalCompanyId()).isNull();
        assertThat(context.requestId()).isEqualTo(requestId);
        assertThat(context.ikalCompanyId()).isEqualTo(ikalCompanyId);
        assertThat(context.legalEntityId()).isEqualTo(legalEntityId);
        assertThat(context.brandId()).isEqualTo(brandId);
        assertThat(context.outletId()).isEqualTo(outletId);
        assertThat(context.kitchenId()).isEqualTo(kitchenId);
    }

    @Test
    void selectedScopeUsesMostSpecificScopeInHierarchy() {
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();

        RequestContext context = RequestContext.anonymous(UUID.randomUUID(), "en")
                .withBrand(brandId)
                .withOutlet(outletId);

        assertThat(context.selectedScope()).contains(new Scope(ScopeType.OUTLET, outletId));
    }

    @Test
    void selectedScopeFallsBackThroughHierarchy() {
        UUID legalEntityId = UUID.randomUUID();

        RequestContext context = RequestContext.anonymous(UUID.randomUUID(), "en")
                .withLegalEntity(legalEntityId);

        assertThat(context.selectedScope()).contains(new Scope(ScopeType.LEGAL_ENTITY, legalEntityId));
    }

    @Test
    void canAccessSelectedScopeUsesCurrentUserScopes() {
        UUID outletId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "oidc-subject",
                Set.of(),
                Set.of(new ResolvedScope(ScopeType.OUTLET, outletId))
        );

        RequestContext context = RequestContext.forUser(UUID.randomUUID(), "en", user)
                .withOutlet(outletId);

        assertThat(context.hasScope(ScopeType.OUTLET, outletId)).isTrue();
        assertThat(context.canAccessSelectedScope()).isTrue();
    }

    @Test
    void canAccessSelectedScopeRejectsMissingUserScope() {
        RequestContext context = RequestContext.forUser(
                        UUID.randomUUID(),
                        "en",
                        new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "oidc-subject", Set.of(), Set.of()))
                .withBrand(UUID.randomUUID());

        assertThat(context.canAccessSelectedScope()).isFalse();
    }

    @Test
    void contextWithoutSelectedScopeIsAccessibleByDefault() {
        RequestContext context = RequestContext.anonymous(UUID.randomUUID(), "en");

        assertThat(context.selectedScope()).isEmpty();
        assertThat(context.canAccessSelectedScope()).isTrue();
    }
}
