package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.LoggingEvent;
import com.ikal.ops.common.context.RequestContextFilter;
import com.ikal.ops.common.context.RequestContextHolder;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import net.logstash.logback.encoder.LogstashEncoder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Guards SKB rule: Ensure request ID is included in structured logs.
 *
 * <p>SKB §9.5 — Request ID for every request must appear in operational structured log output.
 */
@Tag("unit")
class RequestIdIncludedInStructuredLogsTest {

    private static final Path LOGBACK = Path.of("src", "main", "resources", "logback-spring.xml");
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
    void should_documentThatRequestIdIsIncludedInStructuredLogs() throws IOException {
        String logback = Files.readString(LOGBACK, StandardCharsets.UTF_8);
        String filterSource = Files.readString(FILTER_SOURCE, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(logback)
                .contains("LogstashEncoder")
                .contains("<includeMdcKeyName>requestId</includeMdcKeyName>")
                .contains("Ensure request ID is included in structured logs");

        assertThat(filterSource)
                .contains("REQUEST_ID_MDC_KEY")
                .contains("Ensure request ID is included in structured logs")
                .contains("MDC.put(REQUEST_ID_MDC_KEY");

        assertThat(standards)
                .contains("### Request ID in structured logs (mandatory)")
                .contains("**Ensure request ID is included in structured logs.**");
    }

    @Test
    void should_emitRequestIdAsTopLevelJsonFieldWhenPresentInMdc() {
        LogstashEncoder encoder = new LogstashEncoder();
        // Match production whitelist so requestId is always intended for structured output.
        encoder.addIncludeMdcKeyName(RequestContextFilter.REQUEST_ID_MDC_KEY);
        encoder.addIncludeMdcKeyName(RequestContextFilter.CORRELATION_ID_MDC_KEY);
        encoder.start();

        String requestId = "22222222-2222-2222-2222-222222222222";
        byte[] encoded;
        try {
            MDC.put(RequestContextFilter.REQUEST_ID_MDC_KEY, requestId);
            LoggingEvent event = new LoggingEvent();
            event.setLevel(Level.INFO);
            event.setLoggerName("com.ikal.ops.StructuredLogTest");
            event.setThreadName("test-thread");
            event.setMessage("request-scoped log line");
            event.setTimeStamp(System.currentTimeMillis());
            event.setMDCPropertyMap(Map.of(RequestContextFilter.REQUEST_ID_MDC_KEY, requestId));

            encoded = encoder.encode(event);
        } finally {
            MDC.clear();
            encoder.stop();
        }

        String json = new String(encoded, StandardCharsets.UTF_8);
        assertThat(json)
                .contains("\"message\":\"request-scoped log line\"")
                .contains("\"requestId\":\"" + requestId + "\"");
    }

    @Test
    void should_putRequestIdInMdcDuringRequestForStructuredLogging() throws ServletException, IOException {
        UUID requestId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.REQUEST_ID_HEADER, requestId.toString());
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> mdcRequestId = new AtomicReference<>();
        AtomicReference<String> encodedLog = new AtomicReference<>();

        LogstashEncoder encoder = new LogstashEncoder();
        encoder.addIncludeMdcKeyName(RequestContextFilter.REQUEST_ID_MDC_KEY);
        encoder.start();

        try {
            filter.doFilter(request, response, (servletRequest, servletResponse) -> {
                mdcRequestId.set(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY));
                assertThat(RequestContextHolder.require().requestId()).isEqualTo(requestId);

                LoggingEvent event = new LoggingEvent();
                event.setLevel(Level.INFO);
                event.setLoggerName("com.ikal.ops.DuringRequest");
                event.setThreadName("test-thread");
                event.setMessage("inside request");
                event.setTimeStamp(System.currentTimeMillis());
                event.setMDCPropertyMap(
                        Map.of(RequestContextFilter.REQUEST_ID_MDC_KEY, mdcRequestId.get()));
                encodedLog.set(new String(encoder.encode(event), StandardCharsets.UTF_8));
            });
        } finally {
            encoder.stop();
        }

        assertThat(mdcRequestId.get()).isEqualTo(requestId.toString());
        assertThat(encodedLog.get()).contains("\"requestId\":\"" + requestId + "\"");
        assertThat(MDC.get(RequestContextFilter.REQUEST_ID_MDC_KEY)).isNull();
    }

    @Test
    void should_includeClasspathLogbackMdcWhitelistForRequestId() throws IOException {
        String xml = new String(
                new ClassPathResource("logback-spring.xml").getInputStream().readAllBytes(),
                StandardCharsets.UTF_8);

        assertThat(xml)
                .contains("<includeMdcKeyName>requestId</includeMdcKeyName>")
                .contains("STRUCTURED_CONSOLE")
                .contains("net.logstash.logback.encoder.LogstashEncoder");
    }
}
