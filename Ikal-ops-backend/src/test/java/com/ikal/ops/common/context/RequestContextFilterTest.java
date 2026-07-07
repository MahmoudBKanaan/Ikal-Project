package com.ikal.ops.common.context;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.servlet.ServletException;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestContextFilterTest {

    private final RequestContextFilter filter = new RequestContextFilter();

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
        request.addHeader("Accept-Language", "ar-SA,ar;q=0.9,en;q=0.8");
        request.addHeader("X-Forwarded-For", "203.0.113.10, 10.0.0.2");
        request.addHeader("User-Agent", "Ikal-Test-Client");
        request.setRemoteAddr("10.0.0.9");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();
        AtomicReference<String> mdcRequestIdDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) -> {
            contextDuringRequest.set(RequestContextHolder.require());
            mdcRequestIdDuringRequest.set(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY));
        });

        RequestContext context = contextDuringRequest.get();
        assertThat(context.requestId()).isEqualTo(requestId);
        assertThat(context.locale()).isEqualTo("ar-sa");
        assertThat(context.ipAddress()).isEqualTo("203.0.113.10");
        assertThat(context.userAgent()).isEqualTo("Ikal-Test-Client");
        assertThat(mdcRequestIdDuringRequest.get()).isEqualTo(requestId.toString());
        assertThat(response.getHeader(RequestContextFilter.REQUEST_ID_HEADER)).isEqualTo(requestId.toString());
        assertThat(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY)).isNull();
        assertThat(RequestContextHolder.get()).isEmpty();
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
        assertThat(context.ipAddress()).isEqualTo("127.0.0.1");
        assertThat(context.userAgent()).isNull();
        assertThat(response.getHeader(RequestContextFilter.REQUEST_ID_HEADER)).isEqualTo(context.requestId().toString());
        assertThat(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY)).isNull();
        assertThat(RequestContextHolder.get()).isEmpty();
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
    void clearsRequestContextWhenDownstreamFilterThrows() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThatThrownBy(() -> filter.doFilter(request, response, (servletRequest, servletResponse) -> {
            assertThat(RequestContextHolder.get()).isPresent();
            assertThat(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY)).isNotBlank();
            throw new ServletException("downstream failure");
        }))
                .isInstanceOf(ServletException.class)
                .hasMessage("downstream failure");

        assertThat(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY)).isNull();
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
