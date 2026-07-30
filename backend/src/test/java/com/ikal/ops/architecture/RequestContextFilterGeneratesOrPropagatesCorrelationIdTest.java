package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextFilter;
import com.ikal.ops.common.context.RequestContextHolder;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Guards SKB rule: Update RequestContextFilter to generate or propagate correlation ID.
 *
 * <p>SKB §15.5 — {@code correlationId} on RequestContext.
 */
@Tag("unit")
class RequestContextFilterGeneratesOrPropagatesCorrelationIdTest {

    private static final Path FILTER_SOURCE = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "context", "RequestContextFilter.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    private final RequestContextFilter filter = new RequestContextFilter();

    @AfterEach
    void clearContext() {
        MDC.clear();
        RequestContextHolder.clear();
    }

    @Test
    void should_documentThatRequestContextFilterGeneratesOrPropagatesCorrelationId() throws IOException {
        String source = Files.readString(FILTER_SOURCE, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(source)
                .contains("CORRELATION_ID_HEADER")
                .contains("X-Correlation-Id")
                .contains("generateOrPropagateCorrelationId")
                .contains("Update {@code RequestContextFilter} to generate or propagate correlation")
                .contains("CORRELATION_ID_MDC_KEY");

        assertThat(standards)
                .contains("### RequestContextFilter generates or propagates correlation ID")
                .contains(
                        "**Update `RequestContextFilter` to generate or propagate correlation ID.**");
    }

    @Test
    void should_propagateInboundCorrelationIdOntoContextResponseAndMdc()
            throws ServletException, IOException {
        UUID requestId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.REQUEST_ID_HEADER, requestId.toString());
        request.addHeader(RequestContextFilter.CORRELATION_ID_HEADER, "upstream-corr-abc");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();
        AtomicReference<String> mdcDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) -> {
            contextDuringRequest.set(RequestContextHolder.require());
            mdcDuringRequest.set(MDC.get(RequestContextFilter.CORRELATION_ID_MDC_KEY));
        });

        assertThat(contextDuringRequest.get().correlationId()).isEqualTo("upstream-corr-abc");
        assertThat(mdcDuringRequest.get()).isEqualTo("upstream-corr-abc");
        assertThat(response.getHeader(RequestContextFilter.CORRELATION_ID_HEADER))
                .isEqualTo("upstream-corr-abc");
    }

    @Test
    void should_generateCorrelationIdFromRequestIdWhenHeaderMissing()
            throws ServletException, IOException {
        UUID requestId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.REQUEST_ID_HEADER, requestId.toString());
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        assertThat(contextDuringRequest.get().correlationId()).isEqualTo(requestId.toString());
        assertThat(response.getHeader(RequestContextFilter.CORRELATION_ID_HEADER))
                .isEqualTo(requestId.toString());
    }

    @Test
    void should_generateCorrelationIdFromRequestIdWhenHeaderBlank() throws ServletException, IOException {
        UUID requestId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.REQUEST_ID_HEADER, requestId.toString());
        request.addHeader(RequestContextFilter.CORRELATION_ID_HEADER, "   ");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        assertThat(contextDuringRequest.get().correlationId()).isEqualTo(requestId.toString());
        assertThat(response.getHeader(RequestContextFilter.CORRELATION_ID_HEADER))
                .isEqualTo(requestId.toString());
    }
}
