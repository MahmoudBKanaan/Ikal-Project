package com.ikal.ops.common.context;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.api.ApiMeta;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Unit tests for {@link RequestContextFilter}, including SKB request-id and correlation-id
 * generate/propagate, §8.4 locale from {@code Accept-Language}, and §8.8 text direction from
 * locale.
 */
@Tag("unit")
class RequestContextFilterTest {

    private final RequestContextFilter filter = new RequestContextFilter();

    @Test
    void usesAComponentNameThatDoesNotCollideWithSpringBootRequestContextFilter() {
        Component component = RequestContextFilter.class.getAnnotation(Component.class);

        assertThat(component).isNotNull();
        assertThat(component.value()).isEqualTo("ikalRequestContextFilter");
    }

    @AfterEach
    void clearContext() {
        MDC.clear();
        RequestContextHolder.clear();
    }

    @Test
    void createsRequestContextFromHeadersDuringRequest() throws ServletException, IOException {
        UUID requestId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.REQUEST_ID_HEADER, requestId.toString());
        request.addHeader(RequestContextFilter.CORRELATION_ID_HEADER, "corr-from-client-1");
        // Resolve locale from Accept-Language (SKB §8.4)
        request.addHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar-SA,ar;q=0.9,en;q=0.8");
        // Spoofed X-Forwarded-For must be ignored by default (safe client IP resolution)
        request.addHeader(ClientIpResolver.FORWARDED_FOR_HEADER, "203.0.113.10, 10.0.0.2");
        request.addHeader(UserAgentCapture.USER_AGENT_HEADER, "Ikal-Test-Client");
        request.setRemoteAddr("10.0.0.9");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();
        AtomicReference<String> mdcRequestIdDuringRequest = new AtomicReference<>();
        AtomicReference<String> mdcCorrelationIdDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) -> {
            contextDuringRequest.set(RequestContextHolder.require());
            mdcRequestIdDuringRequest.set(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY));
            mdcCorrelationIdDuringRequest.set(MDC.get(RequestContextFilter.CORRELATION_ID_MDC_KEY));
        });

        RequestContext context = contextDuringRequest.get();
        assertThat(context.requestId()).isEqualTo(requestId);
        assertThat(context.locale()).isEqualTo("ar-sa");
        // RequestContext includes direction; Arabic Accept-Language → RTL
        assertThat(context.direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
        // RequestContext includes correlationId from X-Correlation-Id
        assertThat(context.correlationId()).isEqualTo("corr-from-client-1");
        // Safe client IP: default filter ignores X-Forwarded-For
        assertThat(context.ipAddress()).isEqualTo("10.0.0.9");
        assertThat(context.userAgent()).isEqualTo("Ikal-Test-Client");
        assertThat(mdcRequestIdDuringRequest.get()).isEqualTo(requestId.toString());
        assertThat(mdcCorrelationIdDuringRequest.get()).isEqualTo("corr-from-client-1");
        assertThat(response.getHeader(RequestContextFilter.REQUEST_ID_HEADER)).isEqualTo(requestId.toString());
        assertThat(response.getHeader(RequestContextFilter.CORRELATION_ID_HEADER)).isEqualTo("corr-from-client-1");
        assertThat(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY)).isNull();
        assertThat(MDC.get(RequestContextFilter.CORRELATION_ID_MDC_KEY)).isNull();
        assertThat(RequestContextHolder.get()).isEmpty();
    }

    @Test
    void resolvesLocaleFromAcceptLanguageArabic() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        assertThat(filter.resolveLocaleFromAcceptLanguage(request)).isEqualTo("ar");
        assertThat(contextDuringRequest.get().locale()).isEqualTo("ar");
        assertThat(contextDuringRequest.get().direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
    }

    @Test
    void resolvesLocaleFromAcceptLanguageEnglish() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "en");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        assertThat(filter.resolveLocaleFromAcceptLanguage(request)).isEqualTo("en");
        assertThat(contextDuringRequest.get().locale()).isEqualTo("en");
        assertThat(contextDuringRequest.get().direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
    }

    @Test
    void resolvesLocaleFromAcceptLanguageWithQualityAndMultipleRanges() {
        MockHttpServletRequest weighted = new MockHttpServletRequest("GET", "/api/v1/test");
        weighted.addHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar-SA,ar;q=0.9,en;q=0.8");

        MockHttpServletRequest qualityOnly = new MockHttpServletRequest("GET", "/api/v1/test");
        qualityOnly.addHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "en;q=0.8");

        MockHttpServletRequest spaced = new MockHttpServletRequest("GET", "/api/v1/test");
        spaced.addHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "  ar-EG ;q=0.7 , en;q=0.5 ");

        assertThat(filter.resolveLocaleFromAcceptLanguage(weighted)).isEqualTo("ar-SA");
        assertThat(filter.resolveLocaleFromAcceptLanguage(qualityOnly)).isEqualTo("en");
        assertThat(filter.resolveLocaleFromAcceptLanguage(spaced)).isEqualTo("ar-EG");
    }

    @Test
    void defaultsLocaleWhenAcceptLanguageMissingOrBlankOrWildcard() {
        MockHttpServletRequest missing = new MockHttpServletRequest("GET", "/api/v1/test");

        MockHttpServletRequest blank = new MockHttpServletRequest("GET", "/api/v1/test");
        blank.addHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "   ");

        MockHttpServletRequest wildcard = new MockHttpServletRequest("GET", "/api/v1/test");
        wildcard.addHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "*");

        assertThat(filter.resolveLocaleFromAcceptLanguage(missing)).isNull();
        assertThat(filter.resolveLocaleFromAcceptLanguage(blank)).isNull();
        assertThat(filter.resolveLocaleFromAcceptLanguage(wildcard)).isNull();
    }

    @Test
    void acceptLanguageLocaleIsNormalizedOnRequestContext() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "AR-SA");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        // Filter returns raw first tag; RequestContext normalizes to lowercase BCP-47 style
        assertThat(filter.resolveLocaleFromAcceptLanguage(request)).isEqualTo("AR-SA");
        assertThat(contextDuringRequest.get().locale()).isEqualTo("ar-sa");
        assertThat(contextDuringRequest.get().direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
    }

    @Test
    void generatesRequestIdAndUsesRemoteAddressWhenHeadersAreMissing() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.setRemoteAddr("127.0.0.1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        RequestContext context = contextDuringRequest.get();
        assertThat(context.requestId()).isNotNull();
        assertThat(context.locale()).isEqualTo("en");
        // Default English locale → LTR direction on RequestContext
        assertThat(context.direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        // Missing X-Correlation-Id → defaults to request id
        assertThat(context.correlationId()).isEqualTo(context.requestId().toString());
        assertThat(context.ipAddress()).isEqualTo("127.0.0.1");
        assertThat(context.userAgent()).isNull();
        assertThat(response.getHeader(RequestContextFilter.REQUEST_ID_HEADER)).isEqualTo(context.requestId().toString());
        assertThat(response.getHeader(RequestContextFilter.CORRELATION_ID_HEADER))
                .isEqualTo(context.requestId().toString());
        assertThat(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY)).isNull();
        assertThat(MDC.get(RequestContextFilter.CORRELATION_ID_MDC_KEY)).isNull();
        assertThat(RequestContextHolder.get()).isEmpty();
    }

    @Test
    void propagatesCorrelationIdFromHeaderOntoRequestContext() throws ServletException, IOException {
        UUID requestId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.REQUEST_ID_HEADER, requestId.toString());
        request.addHeader(RequestContextFilter.CORRELATION_ID_HEADER, "  multi-hop-corr-9  ");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();
        AtomicReference<String> mdcDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) -> {
            contextDuringRequest.set(RequestContextHolder.require());
            mdcDuringRequest.set(MDC.get(RequestContextFilter.CORRELATION_ID_MDC_KEY));
        });

        assertThat(filter.generateOrPropagateCorrelationId(request, requestId)).isEqualTo("multi-hop-corr-9");
        assertThat(contextDuringRequest.get().correlationId()).isEqualTo("multi-hop-corr-9");
        assertThat(mdcDuringRequest.get()).isEqualTo("multi-hop-corr-9");
        assertThat(response.getHeader(RequestContextFilter.CORRELATION_ID_HEADER)).isEqualTo("multi-hop-corr-9");
    }

    @Test
    void generatesCorrelationIdFromRequestIdWhenHeaderMissing() {
        UUID requestId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");

        assertThat(filter.generateOrPropagateCorrelationId(request, requestId))
                .isEqualTo(requestId.toString());
    }

    @Test
    void generatesCorrelationIdFromRequestIdWhenHeaderBlank() {
        UUID requestId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.CORRELATION_ID_HEADER, "  ");

        assertThat(filter.generateOrPropagateCorrelationId(request, requestId))
                .isEqualTo(requestId.toString());
    }

    @Test
    void propagatesCorrelationIdWhenHeaderPresentAndNonBlank() {
        UUID requestId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.CORRELATION_ID_HEADER, "  client-corr-42  ");

        assertThat(filter.generateOrPropagateCorrelationId(request, requestId))
                .isEqualTo("client-corr-42");
    }

    @Test
    void everyRequestGetsCorrelationIdOnContextResponseAndMdc() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> correlationDuringRequest = new AtomicReference<>();
        AtomicReference<String> mdcDuringRequest = new AtomicReference<>();
        AtomicReference<UUID> requestIdDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) -> {
            RequestContext context = RequestContextHolder.require();
            requestIdDuringRequest.set(context.requestId());
            correlationDuringRequest.set(context.correlationId());
            mdcDuringRequest.set(MDC.get(RequestContextFilter.CORRELATION_ID_MDC_KEY));
            assertThat(context.correlationId()).isNotBlank();
            // Generated path: correlation defaults to request id
            assertThat(context.correlationId()).isEqualTo(context.requestId().toString());
            // Ensure correlation ID is included in structured logs via MDC key correlationId
            assertThat(MDC.get(RequestContextFilter.CORRELATION_ID_MDC_KEY))
                    .isEqualTo(context.correlationId());
            assertThat(RequestContextFilter.CORRELATION_ID_MDC_KEY).isEqualTo("correlationId");
        });

        assertThat(correlationDuringRequest.get()).isEqualTo(requestIdDuringRequest.get().toString());
        assertThat(mdcDuringRequest.get()).isEqualTo(correlationDuringRequest.get());
        assertThat(response.getHeader(RequestContextFilter.CORRELATION_ID_HEADER))
                .isEqualTo(correlationDuringRequest.get());
        assertThat(MDC.get(RequestContextFilter.CORRELATION_ID_MDC_KEY)).isNull();
        assertThat(RequestContextHolder.get()).isEmpty();
    }

    @Test
    void correlationIdMdcKeyIsCorrelationIdForStructuredLogs() {
        assertThat(RequestContextFilter.CORRELATION_ID_MDC_KEY).isEqualTo("correlationId");
    }

    @Test
    void safeClientIpIgnoresXForwardedForByDefault() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.setRemoteAddr("192.0.2.1");
        request.addHeader(ClientIpResolver.FORWARDED_FOR_HEADER, "203.0.113.99");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        assertThat(contextDuringRequest.get().ipAddress()).isEqualTo("192.0.2.1");
    }

    @Test
    void safeClientIpUsesXForwardedForWhenTrustEnabled() throws ServletException, IOException {
        RequestContextFilter trustingFilter = new RequestContextFilter(new ClientIpResolver(true));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.setRemoteAddr("192.0.2.1");
        request.addHeader(ClientIpResolver.FORWARDED_FOR_HEADER, "203.0.113.99, 10.0.0.2");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        trustingFilter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        assertThat(contextDuringRequest.get().ipAddress()).isEqualTo("203.0.113.99");
    }

    @Test
    void safeUserAgentCaptureSanitizesHeader() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(UserAgentCapture.USER_AGENT_HEADER, "  Client\r\nX  ");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        assertThat(contextDuringRequest.get().userAgent()).isEqualTo("ClientX");
    }

    @Test
    void englishAcceptLanguageSetsDirectionLtrOnRequestContext() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "en-US,en;q=0.9");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        RequestContext context = contextDuringRequest.get();
        assertThat(filter.resolveLocaleFromAcceptLanguage(request)).isEqualTo("en-US");
        assertThat(filter.resolveTextDirectionFromLocale("en-US")).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(context.locale()).isEqualTo("en-us");
        assertThat(context.direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
    }

    @Test
    void resolvesTextDirectionFromLocaleRtlForArabic() {
        assertThat(filter.resolveTextDirectionFromLocale("ar")).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(filter.resolveTextDirectionFromLocale("ar-SA")).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(filter.resolveTextDirectionFromLocale("AR")).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(filter.resolveTextDirectionFromLocale("ar-eg")).isEqualTo(ApiMeta.DIRECTION_RTL);
    }

    @Test
    void resolvesTextDirectionFromLocaleLtrForEnglishAndDefault() {
        assertThat(filter.resolveTextDirectionFromLocale("en")).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(filter.resolveTextDirectionFromLocale("en-US")).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(filter.resolveTextDirectionFromLocale("en-GB")).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(filter.resolveTextDirectionFromLocale(null)).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(filter.resolveTextDirectionFromLocale(" ")).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(filter.resolveTextDirectionFromLocale("fr")).isEqualTo(ApiMeta.DIRECTION_LTR);
    }

    @Test
    void filterSetsDirectionFromResolvedLocaleOnRequestContext() throws ServletException, IOException {
        // Arabic Accept-Language → locale ar → direction RTL (resolved by filter from locale)
        MockHttpServletRequest arabic = new MockHttpServletRequest("GET", "/api/v1/test");
        arabic.addHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar");
        MockHttpServletResponse arabicResponse = new MockHttpServletResponse();
        AtomicReference<RequestContext> arabicContext = new AtomicReference<>();

        filter.doFilter(arabic, arabicResponse, (servletRequest, servletResponse) ->
                arabicContext.set(RequestContextHolder.require()));

        String arabicLocale = filter.resolveLocaleFromAcceptLanguage(arabic);
        assertThat(filter.resolveTextDirectionFromLocale(arabicLocale)).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(arabicContext.get().direction()).isEqualTo(ApiMeta.DIRECTION_RTL);

        // English Accept-Language → locale en → direction LTR
        MockHttpServletRequest english = new MockHttpServletRequest("GET", "/api/v1/test");
        english.addHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "en");
        MockHttpServletResponse englishResponse = new MockHttpServletResponse();
        AtomicReference<RequestContext> englishContext = new AtomicReference<>();

        filter.doFilter(english, englishResponse, (servletRequest, servletResponse) ->
                englishContext.set(RequestContextHolder.require()));

        String englishLocale = filter.resolveLocaleFromAcceptLanguage(english);
        assertThat(filter.resolveTextDirectionFromLocale(englishLocale)).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(englishContext.get().direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
    }

    @Test
    void invalidRequestIdHeaderIsReplacedWithGeneratedRequestId() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.REQUEST_ID_HEADER, "not-a-uuid");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        assertThat(contextDuringRequest.get().requestId().toString()).isNotEqualTo("not-a-uuid");
        assertThat(response.getHeader(RequestContextFilter.REQUEST_ID_HEADER))
                .isEqualTo(contextDuringRequest.get().requestId().toString());
        assertThat(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY)).isNull();
        assertThat(RequestContextHolder.get()).isEmpty();
    }

    @Test
    void propagatesValidRequestIdFromHeader() throws ServletException, IOException {
        UUID inbound = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.REQUEST_ID_HEADER, inbound.toString());
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();
        AtomicReference<String> mdcDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) -> {
            contextDuringRequest.set(RequestContextHolder.require());
            mdcDuringRequest.set(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY));
        });

        assertThat(filter.generateOrPropagateRequestId(request)).isEqualTo(inbound);
        assertThat(contextDuringRequest.get().requestId()).isEqualTo(inbound);
        assertThat(mdcDuringRequest.get()).isEqualTo(inbound.toString());
        assertThat(response.getHeader(RequestContextFilter.REQUEST_ID_HEADER)).isEqualTo(inbound.toString());
    }

    @Test
    void propagatesRequestIdWhenHeaderHasSurroundingWhitespace() {
        UUID inbound = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.REQUEST_ID_HEADER, "  " + inbound + "  ");

        assertThat(filter.generateOrPropagateRequestId(request)).isEqualTo(inbound);
    }

    @Test
    void generatesRequestIdWhenHeaderMissingOrBlank() {
        MockHttpServletRequest missing = new MockHttpServletRequest("GET", "/api/v1/test");

        MockHttpServletRequest blank = new MockHttpServletRequest("GET", "/api/v1/test");
        blank.addHeader(RequestContextFilter.REQUEST_ID_HEADER, "   ");

        UUID generatedMissing = filter.generateOrPropagateRequestId(missing);
        UUID generatedBlank = filter.generateOrPropagateRequestId(blank);

        assertThat(generatedMissing).isNotNull();
        assertThat(generatedBlank).isNotNull();
        assertThat(generatedMissing).isNotEqualTo(generatedBlank);
    }

    @Test
    void generatesRequestIdWhenHeaderIsNotValidUuid() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.REQUEST_ID_HEADER, "not-a-uuid");

        UUID generated = filter.generateOrPropagateRequestId(request);

        assertThat(generated).isNotNull();
        assertThat(generated.toString()).isNotEqualTo("not-a-uuid");
    }

    @Test
    void everyRequestGetsARequestIdOnContextResponseAndMdc() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<UUID> requestIdDuringRequest = new AtomicReference<>();
        AtomicReference<String> mdcDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) -> {
            RequestContext context = RequestContextHolder.require();
            requestIdDuringRequest.set(context.requestId());
            mdcDuringRequest.set(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY));
            assertThat(context.requestId()).isNotNull();
            // Ensure request ID is included in structured logs via MDC key requestId
            assertThat(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY))
                    .isEqualTo(context.requestId().toString());
            assertThat(RequestContextFilter.REQUEST_ID_MDC_KEY).isEqualTo("requestId");
        });

        assertThat(requestIdDuringRequest.get()).isNotNull();
        assertThat(mdcDuringRequest.get()).isEqualTo(requestIdDuringRequest.get().toString());
        assertThat(response.getHeader(RequestContextFilter.REQUEST_ID_HEADER))
                .isEqualTo(requestIdDuringRequest.get().toString());
        // Cleared after filter completes
        assertThat(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY)).isNull();
        assertThat(RequestContextHolder.get()).isEmpty();
    }

    @Test
    void requestIdMdcKeyIsRequestIdForStructuredLogs() {
        assertThat(RequestContextFilter.REQUEST_ID_MDC_KEY).isEqualTo("requestId");
    }

    @Test
    void clearsRequestContextWhenDownstreamFilterThrows() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThatThrownBy(() -> filter.doFilter(request, response, (servletRequest, servletResponse) -> {
            assertThat(RequestContextHolder.get()).isPresent();
            assertThat(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY)).isNotBlank();
            assertThat(MDC.get(RequestContextFilter.CORRELATION_ID_MDC_KEY)).isNotBlank();
            throw new ServletException("downstream failure");
        }))
                .isInstanceOf(ServletException.class)
                .hasMessage("downstream failure");

        assertThat(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY)).isNull();
        assertThat(MDC.get(RequestContextFilter.CORRELATION_ID_MDC_KEY)).isNull();
        assertThat(RequestContextHolder.get()).isEmpty();
    }

    @Test
    void participatesInStandardFilterChain() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(response.getHeader(RequestContextFilter.REQUEST_ID_HEADER)).isNotBlank();
        assertThat(RequestContextHolder.get()).isEmpty();
    }
}
