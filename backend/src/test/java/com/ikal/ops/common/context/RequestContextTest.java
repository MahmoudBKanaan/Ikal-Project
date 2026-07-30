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
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link RequestContext}, including SKB direction and correlationId fields.
 *
 * <p>Dedicated four-field coverage (request ID, correlation ID, locale, direction) also lives in
 * {@link RequestContextCoreFieldsTest}.
 */
@Tag("unit")
class RequestContextTest {

    @Test
    void anonymousContextRequiresRequestIdAndDefaultsLocaleDirectionAndCorrelationId() {
        UUID requestId = UUID.randomUUID();

        RequestContext context = RequestContext.anonymous(requestId, " ");

        assertThat(context.requestId()).isEqualTo(requestId);
        assertThat(context.locale()).isEqualTo(ApiMeta.DEFAULT_LOCALE);
        // Default English locale → LTR
        assertThat(context.direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        // Blank correlation id falls back to request id (SKB §15.5 correlationId)
        assertThat(context.correlationId()).isEqualTo(requestId.toString());
        assertThat(context.isAuthenticated()).isFalse();
        assertThat(context.authenticatedUser()).isEmpty();
    }

    @Test
    void contextIncludesCorrelationIdField() {
        UUID requestId = UUID.randomUUID();

        RequestContext defaulted = RequestContext.anonymous(requestId, "en");
        RequestContext explicit = RequestContext.anonymous(
                requestId, "en", null, null, null, "corr-abc-123");

        assertThat(defaulted.correlationId()).isEqualTo(requestId.toString());
        assertThat(explicit.correlationId()).isEqualTo("corr-abc-123");
    }

    @Test
    void withCorrelationIdUpdatesCorrelationValue() {
        UUID requestId = UUID.randomUUID();
        RequestContext context = RequestContext.anonymous(requestId, "en")
                .withCorrelationId("upstream-correlation-1");

        assertThat(context.correlationId()).isEqualTo("upstream-correlation-1");
        assertThat(context.requestId()).isEqualTo(requestId);
    }

    @Test
    void blankCorrelationIdFallsBackToRequestId() {
        UUID requestId = UUID.randomUUID();

        assertThat(RequestContext.anonymous(requestId, "en", null, null, null, "  ").correlationId())
                .isEqualTo(requestId.toString());
        assertThat(RequestContext.anonymous(requestId, "en").withCorrelationId(null).correlationId())
                .isEqualTo(requestId.toString());
    }

    @Test
    void contextIncludesDirectionField() {
        RequestContext english = RequestContext.anonymous(UUID.randomUUID(), "en");
        RequestContext arabic = RequestContext.anonymous(UUID.randomUUID(), "ar");

        assertThat(english.direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(arabic.direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
    }

    @Test
    void setsDirectionRtlForArabicLocale() {
        assertThat(RequestContext.anonymous(UUID.randomUUID(), "ar").direction())
                .isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(RequestContext.anonymous(UUID.randomUUID(), "ar-SA").direction())
                .isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(RequestContext.anonymous(UUID.randomUUID(), " AR ").direction())
                .isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(RequestContext.anonymous(UUID.randomUUID(), "ar_EG").direction())
                .isEqualTo(ApiMeta.DIRECTION_RTL);
    }

    @Test
    void setsDirectionLtrForEnglishLocale() {
        assertThat(RequestContext.anonymous(UUID.randomUUID(), "en").direction())
                .isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(RequestContext.anonymous(UUID.randomUUID(), "en-US").direction())
                .isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(RequestContext.anonymous(UUID.randomUUID(), "en-GB").direction())
                .isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(RequestContext.anonymous(UUID.randomUUID(), null).direction())
                .isEqualTo(ApiMeta.DIRECTION_LTR);
    }

    @Test
    void contextNormalizesLocale() {
        RequestContext context = RequestContext.anonymous(UUID.randomUUID(), " AR ");

        assertThat(context.locale()).isEqualTo("ar");
        assertThat(context.direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
    }

    @Test
    void withDirectionOverridesDerivedDirection() {
        RequestContext context = RequestContext.anonymous(UUID.randomUUID(), "en")
                .withDirection(ApiMeta.DIRECTION_RTL);

        assertThat(context.locale()).isEqualTo("en");
        assertThat(context.direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
    }

    @Test
    void rejectsInvalidDirection() {
        assertThatThrownBy(() -> RequestContext.anonymous(
                        UUID.randomUUID(), "en", "sideways", null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("direction must be LTR or RTL");
    }

    @Test
    void toApiMetaReusesLocaleAndDirection() {
        RequestContext context = RequestContext.anonymous(UUID.randomUUID(), "ar");

        ApiMeta meta = context.toApiMeta();

        assertThat(meta.requestId()).isEqualTo(context.requestId());
        assertThat(meta.locale()).isEqualTo("ar");
        assertThat(meta.direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(meta.timestamp()).isNotNull();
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
        assertThat(context.direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(context.hasPermission("orders.order.read")).isTrue();
        assertThat(context.hasPermission("orders.order.write")).isFalse();
    }

    @Test
    void withMethodsReturnNewContextPreservingDirection() {
        UUID requestId = UUID.randomUUID();
        UUID ikalCompanyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();

        RequestContext original = RequestContext.anonymous(requestId, "ar");
        RequestContext context = original
                .withIkalCompany(ikalCompanyId)
                .withLegalEntity(legalEntityId)
                .withBrand(brandId)
                .withOutlet(outletId)
                .withKitchen(kitchenId);

        assertThat(original.ikalCompanyId()).isNull();
        assertThat(context.requestId()).isEqualTo(requestId);
        assertThat(context.direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(context.correlationId()).isEqualTo(original.correlationId());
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
