package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ApiMeta;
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
 * Guards SKB rule: Update RequestContextFilter to resolve text direction from locale.
 *
 * <p>SKB §8.8 — Direction values: RTL for Arabic, LTR for English.
 */
@Tag("unit")
class RequestContextFilterResolvesTextDirectionFromLocaleTest {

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
    void should_documentThatRequestContextFilterResolvesTextDirectionFromLocale() throws IOException {
        String source = Files.readString(FILTER_SOURCE, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(source)
                .contains("resolveTextDirectionFromLocale")
                .contains("ApiMeta.directionForLocale")
                .contains("Update {@code RequestContextFilter} to resolve text direction from locale")
                .contains("DIRECTION_RTL")
                .contains("DIRECTION_LTR");

        assertThat(standards)
                .contains("### RequestContextFilter resolves text direction from locale")
                .contains(
                        "**Update `RequestContextFilter` to resolve text direction from locale.**");
    }

    @Test
    void should_setDirectionRtlWhenAcceptLanguageIsArabic() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        assertThat(contextDuringRequest.get().locale()).isEqualTo("ar");
        assertThat(contextDuringRequest.get().direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
    }

    @Test
    void should_setDirectionLtrWhenAcceptLanguageIsEnglish() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "en");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        assertThat(contextDuringRequest.get().locale()).isEqualTo("en");
        assertThat(contextDuringRequest.get().direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
    }

    @Test
    void should_setDirectionRtlForArabicRegionalLocale() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar-SA,ar;q=0.9,en;q=0.8");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        assertThat(contextDuringRequest.get().locale()).isEqualTo("ar-sa");
        assertThat(contextDuringRequest.get().direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
    }

    @Test
    void should_setDirectionLtrWhenAcceptLanguageMissing() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<RequestContext> contextDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                contextDuringRequest.set(RequestContextHolder.require()));

        assertThat(contextDuringRequest.get().locale()).isEqualTo(ApiMeta.DEFAULT_LOCALE);
        assertThat(contextDuringRequest.get().direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
    }
}
