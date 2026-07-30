package com.ikal.ops.common.context;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.security.CurrentUser;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Dedicated tests for the four core {@link RequestContext} fields (SKB §8.4, §8.8, §9.5, §15.5).
 *
 * <p><strong>Add RequestContext tests for request ID, correlation ID, locale, and direction.</strong>
 *
 * <p>Covers:
 *
 * <ul>
 *   <li>{@code requestId} — required, stable, propagates into {@link ApiMeta}
 *   <li>{@code correlationId} — explicit value, blank → request id, forUser path
 *   <li>{@code locale} — normalization, default {@code en}, Arabic/English variants
 *   <li>{@code direction} — RTL for Arabic, LTR for English/default, explicit override
 *   <li>All four fields together on factory methods, {@code with*} copies, and {@link
 *       RequestContextFilter}
 * </ul>
 */
@Tag("unit")
class RequestContextCoreFieldsTest {

    private final RequestContextFilter filter = new RequestContextFilter();

    @AfterEach
    void clearContext() {
        MDC.clear();
        RequestContextHolder.clear();
    }

    // -------------------------------------------------------------------------
    // All four fields together
    // -------------------------------------------------------------------------

    @Test
    void anonymousContext_exposesRequestIdCorrelationIdLocaleAndDirectionTogether() {
        // Add RequestContext tests for request ID, correlation ID, locale, and direction.
        UUID requestId = UUID.randomUUID();

        RequestContext context = RequestContext.anonymous(
                requestId, "ar-SA", null, "10.0.0.1", "Ikal-Test", "corr-upstream-1");

        assertThat(context.requestId()).isEqualTo(requestId);
        assertThat(context.correlationId()).isEqualTo("corr-upstream-1");
        assertThat(context.locale()).isEqualTo("ar-sa");
        assertThat(context.direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
    }

    @Test
    void anonymousContext_defaultsCorrelationLocaleAndDirectionWhenNotSupplied() {
        UUID requestId = UUID.randomUUID();

        RequestContext context = RequestContext.anonymous(requestId, null);

        assertThat(context.requestId()).isEqualTo(requestId);
        assertThat(context.correlationId()).isEqualTo(requestId.toString());
        assertThat(context.locale()).isEqualTo(ApiMeta.DEFAULT_LOCALE);
        assertThat(context.direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
    }

    @Test
    void forUser_exposesRequestIdCorrelationIdLocaleAndDirection() {
        UUID requestId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(), companyId, "oidc-subject", Set.of("orders.order.read"), Set.of());

        RequestContext context = RequestContext.forUser(
                requestId, "ar", "10.0.0.2", "Ikal-App", "corr-user-1", user);

        assertThat(context.requestId()).isEqualTo(requestId);
        assertThat(context.correlationId()).isEqualTo("corr-user-1");
        assertThat(context.locale()).isEqualTo("ar");
        assertThat(context.direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(context.isAuthenticated()).isTrue();
        assertThat(context.ikalCompanyId()).isEqualTo(companyId);
    }

    @Test
    void withMethods_preserveRequestIdCorrelationIdLocaleAndDirection() {
        UUID requestId = UUID.randomUUID();
        RequestContext original = RequestContext.anonymous(
                requestId, "ar", ApiMeta.DIRECTION_RTL, null, null, "corr-keep-me");

        RequestContext copy = original
                .withBrand(UUID.randomUUID())
                .withOutlet(UUID.randomUUID());

        assertThat(copy.requestId()).isEqualTo(requestId);
        assertThat(copy.correlationId()).isEqualTo("corr-keep-me");
        assertThat(copy.locale()).isEqualTo("ar");
        assertThat(copy.direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
    }

    // -------------------------------------------------------------------------
    // requestId
    // -------------------------------------------------------------------------

    @Test
    void requestId_isRequiredAndNeverNull() {
        assertThatThrownBy(() -> RequestContext.anonymous(null, "en"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("requestId is required");

        UUID requestId = UUID.randomUUID();
        assertThat(RequestContext.anonymous(requestId, "en").requestId()).isEqualTo(requestId);
    }

    @Test
    void requestId_flowsIntoApiMeta() {
        UUID requestId = UUID.randomUUID();
        RequestContext context = RequestContext.anonymous(requestId, "en");

        ApiMeta meta = context.toApiMeta();

        assertThat(meta.requestId()).isEqualTo(requestId);
        assertThat(meta.requestId()).isEqualTo(context.requestId());
    }

    // -------------------------------------------------------------------------
    // correlationId
    // -------------------------------------------------------------------------

    @Test
    void correlationId_defaultsToRequestIdWhenBlankOrOmitted() {
        UUID requestId = UUID.randomUUID();

        assertThat(RequestContext.anonymous(requestId, "en").correlationId())
                .isEqualTo(requestId.toString());
        assertThat(RequestContext.anonymous(requestId, "en", null, null, null, null).correlationId())
                .isEqualTo(requestId.toString());
        assertThat(RequestContext.anonymous(requestId, "en", null, null, null, "  ").correlationId())
                .isEqualTo(requestId.toString());
        assertThat(RequestContext.anonymous(requestId, "en").withCorrelationId("").correlationId())
                .isEqualTo(requestId.toString());
    }

    @Test
    void correlationId_acceptsExplicitValueAndTrimsWhitespace() {
        UUID requestId = UUID.randomUUID();

        RequestContext context = RequestContext.anonymous(
                requestId, "en", null, null, null, "  hop-trace-42  ");

        assertThat(context.correlationId()).isEqualTo("hop-trace-42");
        assertThat(context.requestId()).isEqualTo(requestId);
        assertThat(context.correlationId()).isNotEqualTo(requestId.toString());
    }

    @Test
    void correlationId_withCorrelationIdUpdatesIndependentlyOfRequestId() {
        UUID requestId = UUID.randomUUID();
        RequestContext context = RequestContext.anonymous(requestId, "ar")
                .withCorrelationId("new-correlation");

        assertThat(context.requestId()).isEqualTo(requestId);
        assertThat(context.correlationId()).isEqualTo("new-correlation");
        assertThat(context.locale()).isEqualTo("ar");
        assertThat(context.direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
    }

    // -------------------------------------------------------------------------
    // locale
    // -------------------------------------------------------------------------

    @Test
    void locale_defaultsToEnglishWhenNullOrBlank() {
        assertThat(RequestContext.anonymous(UUID.randomUUID(), null).locale())
                .isEqualTo(ApiMeta.DEFAULT_LOCALE);
        assertThat(RequestContext.anonymous(UUID.randomUUID(), "   ").locale())
                .isEqualTo(ApiMeta.DEFAULT_LOCALE);
        assertThat(RequestContext.anonymous(UUID.randomUUID(), "").locale())
                .isEqualTo(ApiMeta.DEFAULT_LOCALE);
    }

    @Test
    void locale_normalizesCaseAndSeparators() {
        assertThat(RequestContext.anonymous(UUID.randomUUID(), " AR ").locale()).isEqualTo("ar");
        assertThat(RequestContext.anonymous(UUID.randomUUID(), "ar_SA").locale()).isEqualTo("ar-sa");
        assertThat(RequestContext.anonymous(UUID.randomUUID(), "en-US").locale()).isEqualTo("en-us");
        assertThat(RequestContext.anonymous(UUID.randomUUID(), "EN").locale()).isEqualTo("en");
    }

    // -------------------------------------------------------------------------
    // direction
    // -------------------------------------------------------------------------

    @Test
    void direction_isRtlForArabicLocales() {
        assertThat(RequestContext.anonymous(UUID.randomUUID(), "ar").direction())
                .isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(RequestContext.anonymous(UUID.randomUUID(), "ar-SA").direction())
                .isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(RequestContext.anonymous(UUID.randomUUID(), "ar_EG").direction())
                .isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(RequestContext.anonymous(UUID.randomUUID(), " AR ").direction())
                .isEqualTo(ApiMeta.DIRECTION_RTL);
    }

    @Test
    void direction_isLtrForEnglishAndDefaultLocales() {
        assertThat(RequestContext.anonymous(UUID.randomUUID(), "en").direction())
                .isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(RequestContext.anonymous(UUID.randomUUID(), "en-US").direction())
                .isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(RequestContext.anonymous(UUID.randomUUID(), "en-GB").direction())
                .isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(RequestContext.anonymous(UUID.randomUUID(), null).direction())
                .isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(RequestContext.anonymous(UUID.randomUUID(), "fr").direction())
                .isEqualTo(ApiMeta.DIRECTION_LTR);
    }

    @Test
    void direction_explicitOverrideAndRejectsInvalid() {
        RequestContext overridden = RequestContext.anonymous(UUID.randomUUID(), "en")
                .withDirection(ApiMeta.DIRECTION_RTL);

        assertThat(overridden.locale()).isEqualTo("en");
        assertThat(overridden.direction()).isEqualTo(ApiMeta.DIRECTION_RTL);

        assertThatThrownBy(() -> RequestContext.anonymous(
                        UUID.randomUUID(), "en", "diagonal", null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("direction must be LTR or RTL");
    }

    @Test
    void toApiMeta_reusesRequestIdLocaleAndDirection() {
        UUID requestId = UUID.randomUUID();
        RequestContext context = RequestContext.anonymous(
                requestId, "ar", null, null, null, "corr-meta-1");

        ApiMeta meta = context.toApiMeta();

        assertThat(meta.requestId()).isEqualTo(requestId);
        assertThat(meta.locale()).isEqualTo("ar");
        assertThat(meta.direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(meta.timestamp()).isNotNull();
        // correlationId is on RequestContext (logs/headers), not ApiMeta
        assertThat(context.correlationId()).isEqualTo("corr-meta-1");
    }

    // -------------------------------------------------------------------------
    // RequestContextFilter — all four fields on the HTTP path
    // -------------------------------------------------------------------------

    @Test
    void filter_populatesRequestIdCorrelationIdLocaleAndDirectionFromHeaders()
            throws ServletException, IOException {
        // Add RequestContext tests for request ID, correlation ID, locale, and direction.
        UUID requestId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/probe/context");
        request.addHeader(RequestContextFilter.REQUEST_ID_HEADER, requestId.toString());
        request.addHeader(RequestContextFilter.CORRELATION_ID_HEADER, "filter-corr-99");
        request.addHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar-SA,ar;q=0.9,en;q=0.8");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> during = new AtomicReference<>();

        filter.doFilter(request, response, (req, res) -> during.set(RequestContextHolder.require()));

        RequestContext context = during.get();
        assertThat(context.requestId()).isEqualTo(requestId);
        assertThat(context.correlationId()).isEqualTo("filter-corr-99");
        assertThat(context.locale()).isEqualTo("ar-sa");
        assertThat(context.direction()).isEqualTo(ApiMeta.DIRECTION_RTL);

        assertThat(response.getHeader(RequestContextFilter.REQUEST_ID_HEADER)).isEqualTo(requestId.toString());
        assertThat(response.getHeader(RequestContextFilter.CORRELATION_ID_HEADER)).isEqualTo("filter-corr-99");
    }

    @Test
    void filter_generatesRequestIdAndCorrelationIdAndDefaultsLocaleDirectionWhenHeadersMissing()
            throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/probe/context");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> during = new AtomicReference<>();

        filter.doFilter(request, response, (req, res) -> during.set(RequestContextHolder.require()));

        RequestContext context = during.get();
        assertThat(context.requestId()).isNotNull();
        assertThat(context.correlationId()).isEqualTo(context.requestId().toString());
        assertThat(context.locale()).isEqualTo(ApiMeta.DEFAULT_LOCALE);
        assertThat(context.direction()).isEqualTo(ApiMeta.DIRECTION_LTR);

        assertThat(response.getHeader(RequestContextFilter.REQUEST_ID_HEADER))
                .isEqualTo(context.requestId().toString());
        assertThat(response.getHeader(RequestContextFilter.CORRELATION_ID_HEADER))
                .isEqualTo(context.correlationId());
    }

    @Test
    void filter_englishAcceptLanguage_setsLtrAndPropagatesIds() throws ServletException, IOException {
        UUID requestId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/probe/context");
        request.addHeader(RequestContextFilter.REQUEST_ID_HEADER, requestId.toString());
        request.addHeader(RequestContextFilter.CORRELATION_ID_HEADER, "en-corr");
        request.addHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "en-US");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> during = new AtomicReference<>();

        filter.doFilter(request, response, (req, res) -> during.set(RequestContextHolder.require()));

        RequestContext context = during.get();
        assertThat(context.requestId()).isEqualTo(requestId);
        assertThat(context.correlationId()).isEqualTo("en-corr");
        assertThat(context.locale()).isEqualTo("en-us");
        assertThat(context.direction()).isEqualTo(ApiMeta.DIRECTION_LTR);

        ApiMeta meta = context.toApiMeta();
        assertThat(meta.requestId()).isEqualTo(requestId);
        assertThat(meta.locale()).isEqualTo("en-us");
        assertThat(meta.direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
    }

    @Test
    void filter_putsRequestIdAndCorrelationIdInMdcDuringRequest() throws ServletException, IOException {
        UUID requestId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/probe/context");
        request.addHeader(RequestContextFilter.REQUEST_ID_HEADER, requestId.toString());
        request.addHeader(RequestContextFilter.CORRELATION_ID_HEADER, "mdc-corr");
        request.addHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> mdcRequestId = new AtomicReference<>();
        AtomicReference<String> mdcCorrelationId = new AtomicReference<>();
        AtomicReference<RequestContext> during = new AtomicReference<>();

        filter.doFilter(request, response, (req, res) -> {
            during.set(RequestContextHolder.require());
            mdcRequestId.set(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY));
            mdcCorrelationId.set(MDC.get(RequestContextFilter.CORRELATION_ID_MDC_KEY));
        });

        assertThat(during.get().requestId()).isEqualTo(requestId);
        assertThat(during.get().correlationId()).isEqualTo("mdc-corr");
        assertThat(during.get().locale()).isEqualTo("ar");
        assertThat(during.get().direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(mdcRequestId.get()).isEqualTo(requestId.toString());
        assertThat(mdcCorrelationId.get()).isEqualTo("mdc-corr");
        assertThat(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY)).isNull();
        assertThat(MDC.get(RequestContextFilter.CORRELATION_ID_MDC_KEY)).isNull();
    }
}
