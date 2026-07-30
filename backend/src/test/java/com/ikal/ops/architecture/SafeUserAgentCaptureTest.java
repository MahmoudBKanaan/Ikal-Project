package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextFilter;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.common.context.UserAgentCapture;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Guards SKB rule: Add safe user-agent capture.
 *
 * <p>SKB §15.5 — {@code userAgent} on RequestContext must be sanitized for storage and logs.
 */
@Tag("unit")
class SafeUserAgentCaptureTest {

    private static final Path CAPTURE_SOURCE = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "context", "UserAgentCapture.java");
    private static final Path FILTER_SOURCE = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "context", "RequestContextFilter.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @AfterEach
    void clearContext() {
        MDC.clear();
        RequestContextHolder.clear();
    }

    @Test
    void should_documentSafeUserAgentCapture() throws IOException {
        String capture = Files.readString(CAPTURE_SOURCE, StandardCharsets.UTF_8);
        String filter = Files.readString(FILTER_SOURCE, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(capture)
                .contains("Add safe user-agent capture")
                .contains("MAX_USER_AGENT_LENGTH")
                .contains("USER_AGENT_HEADER")
                .contains("sanitize");

        assertThat(filter)
                .contains("UserAgentCapture")
                .contains("Add safe user-agent capture")
                .contains("userAgentCapture.capture");

        assertThat(standards)
                .contains("### Safe user-agent capture (mandatory)")
                .contains("**Add safe user-agent capture.**");
    }

    @Test
    void should_storeSanitizedUserAgentOnRequestContext() throws ServletException, IOException {
        RequestContextFilter filter = new RequestContextFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(UserAgentCapture.USER_AGENT_HEADER, "  Ikal-Client/2.0  ");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        assertThat(contextDuringRequest.get().userAgent()).isEqualTo("Ikal-Client/2.0");
    }

    @Test
    void should_stripControlCharactersFromUserAgentInFilter() throws ServletException, IOException {
        RequestContextFilter filter = new RequestContextFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(UserAgentCapture.USER_AGENT_HEADER, "GoodAgent\r\nInjected: evil");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        assertThat(contextDuringRequest.get().userAgent()).isEqualTo("GoodAgentInjected: evil");
        assertThat(contextDuringRequest.get().userAgent()).doesNotContain("\r").doesNotContain("\n");
    }

    @Test
    void should_boundUserAgentLengthInFilter() throws ServletException, IOException {
        RequestContextFilter filter = new RequestContextFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(
                UserAgentCapture.USER_AGENT_HEADER,
                "B".repeat(UserAgentCapture.MAX_USER_AGENT_LENGTH + 50));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        assertThat(contextDuringRequest.get().userAgent())
                .hasSize(UserAgentCapture.MAX_USER_AGENT_LENGTH);
    }
}
