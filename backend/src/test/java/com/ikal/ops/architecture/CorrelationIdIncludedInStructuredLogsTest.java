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
 * Guards SKB rule: Ensure correlation ID is included in structured logs.
 *
 * <p>SKB §15.5 — {@code correlationId} must appear in operational structured log output.
 */
@Tag("unit")
class CorrelationIdIncludedInStructuredLogsTest {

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
    void should_documentThatCorrelationIdIsIncludedInStructuredLogs() throws IOException {
        String logback = Files.readString(LOGBACK, StandardCharsets.UTF_8);
        String filterSource = Files.readString(FILTER_SOURCE, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(logback)
                .contains("LogstashEncoder")
                .contains("<includeMdcKeyName>correlationId</includeMdcKeyName>")
                .contains("Ensure correlation ID is included in structured logs");

        assertThat(filterSource)
                .contains("CORRELATION_ID_MDC_KEY")
                .contains("Ensure correlation ID is included in structured logs")
                .contains("MDC.put(CORRELATION_ID_MDC_KEY");

        assertThat(standards)
                .contains("### Correlation ID in structured logs (mandatory)")
                .contains("**Ensure correlation ID is included in structured logs.**");
    }

    @Test
    void should_emitCorrelationIdAsTopLevelJsonFieldWhenPresentInMdc() {
        LogstashEncoder encoder = new LogstashEncoder();
        encoder.addIncludeMdcKeyName(RequestContextFilter.REQUEST_ID_MDC_KEY);
        encoder.addIncludeMdcKeyName(RequestContextFilter.CORRELATION_ID_MDC_KEY);
        encoder.start();

        String correlationId = "upstream-corr-xyz-9";
        byte[] encoded;
        try {
            MDC.put(RequestContextFilter.CORRELATION_ID_MDC_KEY, correlationId);
            LoggingEvent event = new LoggingEvent();
            event.setLevel(Level.INFO);
            event.setLoggerName("com.ikal.ops.StructuredLogCorrelationTest");
            event.setThreadName("test-thread");
            event.setMessage("correlation-scoped log line");
            event.setTimeStamp(System.currentTimeMillis());
            event.setMDCPropertyMap(Map.of(RequestContextFilter.CORRELATION_ID_MDC_KEY, correlationId));

            encoded = encoder.encode(event);
        } finally {
            MDC.clear();
            encoder.stop();
        }

        String json = new String(encoded, StandardCharsets.UTF_8);
        assertThat(json)
                .contains("\"message\":\"correlation-scoped log line\"")
                .contains("\"correlationId\":\"" + correlationId + "\"");
    }

    @Test
    void should_putCorrelationIdInMdcDuringRequestForStructuredLogging()
            throws ServletException, IOException {
        UUID requestId = UUID.randomUUID();
        String correlationId = "multi-hop-corr-structured-1";
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.REQUEST_ID_HEADER, requestId.toString());
        request.addHeader(RequestContextFilter.CORRELATION_ID_HEADER, correlationId);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> mdcCorrelationId = new AtomicReference<>();
        AtomicReference<String> encodedLog = new AtomicReference<>();

        LogstashEncoder encoder = new LogstashEncoder();
        encoder.addIncludeMdcKeyName(RequestContextFilter.CORRELATION_ID_MDC_KEY);
        encoder.start();

        try {
            filter.doFilter(request, response, (servletRequest, servletResponse) -> {
                mdcCorrelationId.set(MDC.get(RequestContextFilter.CORRELATION_ID_MDC_KEY));
                assertThat(RequestContextHolder.require().correlationId()).isEqualTo(correlationId);

                LoggingEvent event = new LoggingEvent();
                event.setLevel(Level.INFO);
                event.setLoggerName("com.ikal.ops.DuringRequestCorrelation");
                event.setThreadName("test-thread");
                event.setMessage("inside request with correlation");
                event.setTimeStamp(System.currentTimeMillis());
                event.setMDCPropertyMap(
                        Map.of(RequestContextFilter.CORRELATION_ID_MDC_KEY, mdcCorrelationId.get()));
                encodedLog.set(new String(encoder.encode(event), StandardCharsets.UTF_8));
            });
        } finally {
            encoder.stop();
        }

        assertThat(mdcCorrelationId.get()).isEqualTo(correlationId);
        assertThat(encodedLog.get()).contains("\"correlationId\":\"" + correlationId + "\"");
        assertThat(MDC.get(RequestContextFilter.CORRELATION_ID_MDC_KEY)).isNull();
    }

    @Test
    void should_emitGeneratedCorrelationIdInStructuredLogsWhenHeaderMissing()
            throws ServletException, IOException {
        UUID requestId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");
        request.addHeader(RequestContextFilter.REQUEST_ID_HEADER, requestId.toString());
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> mdcCorrelationId = new AtomicReference<>();
        AtomicReference<String> encodedLog = new AtomicReference<>();

        LogstashEncoder encoder = new LogstashEncoder();
        encoder.addIncludeMdcKeyName(RequestContextFilter.CORRELATION_ID_MDC_KEY);
        encoder.start();

        try {
            filter.doFilter(request, response, (servletRequest, servletResponse) -> {
                mdcCorrelationId.set(MDC.get(RequestContextFilter.CORRELATION_ID_MDC_KEY));
                // Generated path: correlation id defaults to request id
                assertThat(mdcCorrelationId.get()).isEqualTo(requestId.toString());

                LoggingEvent event = new LoggingEvent();
                event.setLevel(Level.INFO);
                event.setLoggerName("com.ikal.ops.GeneratedCorrelation");
                event.setThreadName("test-thread");
                event.setMessage("generated correlation log");
                event.setTimeStamp(System.currentTimeMillis());
                event.setMDCPropertyMap(
                        Map.of(RequestContextFilter.CORRELATION_ID_MDC_KEY, mdcCorrelationId.get()));
                encodedLog.set(new String(encoder.encode(event), StandardCharsets.UTF_8));
            });
        } finally {
            encoder.stop();
        }

        assertThat(encodedLog.get()).contains("\"correlationId\":\"" + requestId + "\"");
    }

    @Test
    void should_includeClasspathLogbackMdcWhitelistForCorrelationId() throws IOException {
        String xml = new String(
                new ClassPathResource("logback-spring.xml").getInputStream().readAllBytes(),
                StandardCharsets.UTF_8);

        assertThat(xml)
                .contains("<includeMdcKeyName>correlationId</includeMdcKeyName>")
                .contains("STRUCTURED_CONSOLE")
                .contains("net.logstash.logback.encoder.LogstashEncoder");
    }
}
