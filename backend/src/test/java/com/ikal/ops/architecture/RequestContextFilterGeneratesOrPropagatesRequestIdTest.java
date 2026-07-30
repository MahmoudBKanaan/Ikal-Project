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
 * Guards SKB rule: Update RequestContextFilter to generate or propagate request ID.
 *
 * <p>SKB §9.5 — Request ID for every request; §15.5 — {@code requestId} on RequestContext.
 */
@Tag("unit")
class RequestContextFilterGeneratesOrPropagatesRequestIdTest {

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
    void should_documentThatRequestContextFilterGeneratesOrPropagatesRequestId() throws IOException {
        String source = Files.readString(FILTER_SOURCE, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(source)
                .contains("REQUEST_ID_HEADER")
                .contains("X-Request-Id")
                .contains("generateOrPropagateRequestId")
                .contains("Update {@code RequestContextFilter} to generate or propagate request ID")
                .contains("UUID.randomUUID()");

        assertThat(standards)
                .contains("### RequestContextFilter generates or propagates request ID")
                .contains(
                        "**Update `RequestContextFilter` to generate or propagate request ID.**");
    }

    @Test
    void should_propagateValidInboundRequestIdOntoContextAndResponse() throws ServletException, IOException {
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

        assertThat(contextDuringRequest.get().requestId()).isEqualTo(inbound);
        assertThat(mdcDuringRequest.get()).isEqualTo(inbound.toString());
        assertThat(response.getHeader(RequestContextFilter.REQUEST_ID_HEADER)).isEqualTo(inbound.toString());
    }

    @Test
    void should_generateRequestIdWhenHeaderMissing() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        UUID generated = contextDuringRequest.get().requestId();
        assertThat(generated).isNotNull();
        assertThat(response.getHeader(RequestContextFilter.REQUEST_ID_HEADER)).isEqualTo(generated.toString());
    }

    @Test
    void should_generateRequestIdWhenHeaderIsNotAValidUuid() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.REQUEST_ID_HEADER, "not-a-uuid");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        UUID generated = contextDuringRequest.get().requestId();
        assertThat(generated.toString()).isNotEqualTo("not-a-uuid");
        assertThat(response.getHeader(RequestContextFilter.REQUEST_ID_HEADER)).isEqualTo(generated.toString());
    }
}
