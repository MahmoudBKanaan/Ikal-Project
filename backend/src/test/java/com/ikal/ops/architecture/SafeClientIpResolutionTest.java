package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.context.ClientIpResolver;
import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextFilter;
import com.ikal.ops.common.context.RequestContextHolder;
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
 * Guards SKB rule: Add safe client IP resolution.
 *
 * <p>SKB §15.5 — {@code ipAddress} on RequestContext must be resolved without trusting spoofable
 * client headers by default.
 */
@Tag("unit")
class SafeClientIpResolutionTest {

    private static final Path RESOLVER_SOURCE = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "context", "ClientIpResolver.java");
    private static final Path FILTER_SOURCE = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "context", "RequestContextFilter.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path APPLICATION_YML = Path.of("src", "main", "resources", "application.yml");

    @AfterEach
    void clearContext() {
        MDC.clear();
        RequestContextHolder.clear();
    }

    @Test
    void should_documentSafeClientIpResolution() throws IOException {
        String resolver = Files.readString(RESOLVER_SOURCE, StandardCharsets.UTF_8);
        String filter = Files.readString(FILTER_SOURCE, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);
        String yml = Files.readString(APPLICATION_YML, StandardCharsets.UTF_8);

        assertThat(resolver)
                .contains("Add safe client IP resolution")
                .contains("trust-forwarded-headers")
                .contains("FORWARDED_FOR_HEADER")
                .contains("isValidIpLiteral");

        assertThat(filter)
                .contains("ClientIpResolver")
                .contains("Add safe client IP resolution")
                .contains("clientIpResolver.resolve");

        assertThat(standards)
                .contains("### Safe client IP resolution (mandatory)")
                .contains("**Add safe client IP resolution.**");

        assertThat(yml)
                .contains("trust-forwarded-headers")
                .contains("IKAL_TRUST_FORWARDED_HEADERS");
    }

    @Test
    void should_ignoreSpoofedXForwardedForByDefaultInFilter() throws ServletException, IOException {
        RequestContextFilter filter = new RequestContextFilter(); // safe default
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.setRemoteAddr("10.0.0.9");
        request.addHeader(ClientIpResolver.FORWARDED_FOR_HEADER, "203.0.113.10");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        assertThat(filter.clientIpResolver().trustsForwardedHeaders()).isFalse();
        assertThat(contextDuringRequest.get().ipAddress()).isEqualTo("10.0.0.9");
    }

    @Test
    void should_useXForwardedForWhenTrustEnabledInFilter() throws ServletException, IOException {
        RequestContextFilter filter = new RequestContextFilter(new ClientIpResolver(true));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.setRemoteAddr("10.0.0.9");
        request.addHeader(ClientIpResolver.FORWARDED_FOR_HEADER, "203.0.113.10, 10.0.0.2");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        assertThat(contextDuringRequest.get().ipAddress()).isEqualTo("203.0.113.10");
    }

    @Test
    void should_rejectInvalidForwardedIpEvenWhenTrustEnabled() {
        ClientIpResolver resolver = new ClientIpResolver(true);

        assertThat(resolver.resolve("not-an-ip", null, null, "192.0.2.1")).isEqualTo("192.0.2.1");
        assertThat(resolver.resolve("evil.example.com", null, null, "192.0.2.1")).isEqualTo("192.0.2.1");
    }
}
