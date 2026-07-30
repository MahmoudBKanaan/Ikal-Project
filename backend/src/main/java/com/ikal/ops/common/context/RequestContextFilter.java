package com.ikal.ops.common.context;

import com.ikal.ops.common.api.ApiMeta;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Establishes {@link RequestContext} for each HTTP request, including request id, locale,
 * direction, correlation id, safe client IP, and safe user-agent (SKB §8.4, §8.8, §9.5, §15.5).
 *
 * <p><strong>Add safe client IP resolution.</strong> Client IP is resolved via
 * {@link ClientIpResolver} (does not trust spoofable forward headers unless explicitly enabled).
 *
 * <p><strong>Add safe user-agent capture.</strong> User-Agent is captured via
 * {@link UserAgentCapture} (control characters stripped, length bounded).
 *
 * <p><strong>Update {@code RequestContextFilter} to generate or propagate request ID.</strong>
 * Every request gets a UUID request id: propagated from {@code X-Request-Id} when valid, otherwise
 * generated. The id is set on {@link RequestContext}, echoed on the response, and placed in MDC.
 *
 * <p><strong>Ensure request ID is included in structured logs.</strong> The filter puts
 * {@link #REQUEST_ID_MDC_KEY} ({@code requestId}) into SLF4J MDC for the duration of the request so
 * LogstashEncoder emits it as a top-level field on every structured log line (see
 * {@code logback-spring.xml}).
 *
 * <p><strong>Update {@code RequestContextFilter} to generate or propagate correlation ID.</strong>
 * Every request gets a correlation id: propagated from {@code X-Correlation-Id} when present,
 * otherwise generated from the request id. Set on context, response, and MDC.
 *
 * <p><strong>Ensure correlation ID is included in structured logs.</strong> The filter puts
 * {@link #CORRELATION_ID_MDC_KEY} ({@code correlationId}) into SLF4J MDC for the duration of the
 * request so LogstashEncoder emits it as a top-level field on every structured log line (see
 * {@code logback-spring.xml}).
 *
 * <p><strong>Update {@code RequestContextFilter} to resolve locale from {@code
 * Accept-Language}.</strong> Locale is taken from the {@code Accept-Language} header on every
 * request; missing/blank values fall through so the default locale ({@code en}) applies.
 *
 * <p><strong>Update {@code RequestContextFilter} to resolve text direction from locale.</strong>
 * Direction is derived from the resolved locale: {@code RTL} for Arabic, {@code LTR} for English
 * and other non-Arabic locales (SKB §8.8).
 */
@Component("ikalRequestContextFilter")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestContextFilter extends OncePerRequestFilter {

    /**
     * HTTP header used to propagate an inbound request id (SKB §9.5 — Request ID for every
     * request).
     */
    public static final String REQUEST_ID_HEADER = "X-Request-Id";

    /**
     * HTTP header used to propagate an inbound correlation id for multi-hop / log correlation
     * (SKB §15.5).
     */
    public static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

    /**
     * HTTP header used to resolve request locale (SKB §8.4).
     */
    public static final String ACCEPT_LANGUAGE_HEADER = "Accept-Language";

    /**
     * MDC key for the request id in structured logs ({@code logback-spring.xml} /
     * LogstashEncoder). <strong>Ensure request ID is included in structured logs.</strong>
     */
    public static final String REQUEST_ID_MDC_KEY = "requestId";

    /**
     * MDC key for the correlation id in structured logs ({@code logback-spring.xml} /
     * LogstashEncoder). <strong>Ensure correlation ID is included in structured logs.</strong>
     */
    public static final String CORRELATION_ID_MDC_KEY = "correlationId";

    private final ClientIpResolver clientIpResolver;
    private final UserAgentCapture userAgentCapture;

    /**
     * Default constructor for tests and environments without full DI.
     * Uses safe IP resolution (no trusted forward headers) and safe user-agent capture.
     */
    public RequestContextFilter() {
        this(new ClientIpResolver(false), new UserAgentCapture());
    }

    public RequestContextFilter(ClientIpResolver clientIpResolver) {
        this(clientIpResolver, new UserAgentCapture());
    }

    @Autowired
    public RequestContextFilter(ClientIpResolver clientIpResolver, UserAgentCapture userAgentCapture) {
        this.clientIpResolver = Objects.requireNonNull(clientIpResolver, "clientIpResolver is required");
        this.userAgentCapture = Objects.requireNonNull(userAgentCapture, "userAgentCapture is required");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        // Generate or propagate request ID (SKB §9.5 / §15.5).
        UUID requestId = generateOrPropagateRequestId(request);
        // Generate or propagate correlation ID (SKB §15.5).
        String correlationId = generateOrPropagateCorrelationId(request, requestId);
        // Resolve locale from Accept-Language (SKB §8.4).
        String locale = resolveLocaleFromAcceptLanguage(request);
        // Resolve text direction from locale (SKB §8.8) — RTL for Arabic, LTR for English/default.
        String direction = resolveTextDirectionFromLocale(locale);
        // Safe client IP resolution (SKB §15.5) — do not trust spoofable headers by default.
        String ipAddress = clientIpResolver.resolve(request);
        // Safe user-agent capture (SKB §15.5) — strip controls, bound length.
        String userAgent = userAgentCapture.capture(request);

        RequestContext context = RequestContext.anonymous(
                requestId,
                locale,
                direction,
                ipAddress,
                userAgent,
                correlationId);

        RequestContextHolder.set(context);
        // Ensure request ID and correlation ID are included in structured logs via MDC.
        MDC.put(REQUEST_ID_MDC_KEY, context.requestId().toString());
        MDC.put(CORRELATION_ID_MDC_KEY, context.correlationId());
        // Echo ids on the response so clients can correlate logs and support tickets.
        response.setHeader(REQUEST_ID_HEADER, context.requestId().toString());
        response.setHeader(CORRELATION_ID_HEADER, context.correlationId());
        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(CORRELATION_ID_MDC_KEY);
            MDC.remove(REQUEST_ID_MDC_KEY);
            RequestContextHolder.clear();
        }
    }

    /**
     * Generates or propagates the request id for this HTTP request (SKB §9.5, §15.5).
     *
     * <p><strong>Update {@code RequestContextFilter} to generate or propagate request ID.</strong>
     *
     * <ul>
     *   <li><strong>Propagate</strong> — when {@link #REQUEST_ID_HEADER} ({@code X-Request-Id})
     *       contains a valid UUID, reuse that value as {@link RequestContext#requestId()}.
     *   <li><strong>Generate</strong> — when the header is missing, blank, or not a valid UUID,
     *       create a new random UUID so every request still has a request id.
     * </ul>
     *
     * <p>The resolved id is always set on {@link RequestContext}, written to MDC under
     * {@link #REQUEST_ID_MDC_KEY}, and echoed on the response via {@link #REQUEST_ID_HEADER}.
     */
    UUID generateOrPropagateRequestId(HttpServletRequest request) {
        String inboundRequestId = request.getHeader(REQUEST_ID_HEADER);
        if (inboundRequestId == null || inboundRequestId.isBlank()) {
            return UUID.randomUUID();
        }
        try {
            return UUID.fromString(inboundRequestId.trim());
        } catch (IllegalArgumentException ignored) {
            // Invalid client value — generate a new id rather than fail the request.
            return UUID.randomUUID();
        }
    }

    /**
     * Generates or propagates the correlation id for this HTTP request (SKB §15.5).
     *
     * <p><strong>Update {@code RequestContextFilter} to generate or propagate correlation
     * ID.</strong>
     *
     * <ul>
     *   <li><strong>Propagate</strong> — when {@link #CORRELATION_ID_HEADER} ({@code
     *       X-Correlation-Id}) is non-blank, reuse the trimmed value as
     *       {@link RequestContext#correlationId()}.
     *   <li><strong>Generate</strong> — when the header is missing or blank, generate a
     *       correlation id from the request id ({@code requestId.toString()}) so every request
     *       still has a correlation value for logs and downstream hops.
     * </ul>
     *
     * <p>The resolved correlation id is always set on {@link RequestContext}, written to MDC under
     * {@link #CORRELATION_ID_MDC_KEY}, and echoed on the response via {@link #CORRELATION_ID_HEADER}.
     *
     * @param requestId the request id already generated or propagated for this request; used when
     *     generating a correlation id
     */
    String generateOrPropagateCorrelationId(HttpServletRequest request, UUID requestId) {
        String inboundCorrelationId = request.getHeader(CORRELATION_ID_HEADER);
        if (inboundCorrelationId == null || inboundCorrelationId.isBlank()) {
            // Generate from request id so correlation is always present and ties to this request.
            return requestId.toString();
        }
        return inboundCorrelationId.trim();
    }

    /**
     * Resolves the request locale from the {@code Accept-Language} header (SKB §8.4).
     *
     * <p><strong>Update {@code RequestContextFilter} to resolve locale from {@code
     * Accept-Language}.</strong>
     *
     * <p>Behavior:
     *
     * <ul>
     *   <li>Reads {@link #ACCEPT_LANGUAGE_HEADER}.
     *   <li>Uses the first language range (comma-separated list), ignoring quality factors
     *       ({@code ;q=…}).
     *   <li>Trims whitespace; treats {@code *} and empty tags as absent.
     *   <li>Returns {@code null} when the header is missing/blank so {@link RequestContext}
     *       applies the default English locale.
     * </ul>
     *
     * <p>Examples: {@code ar} → {@code ar}; {@code ar-SA,ar;q=0.9,en;q=0.8} → {@code ar-SA};
     * {@code en-US,en;q=0.9} → {@code en-US}.
     */
    String resolveLocaleFromAcceptLanguage(HttpServletRequest request) {
        String languageHeader = request.getHeader(ACCEPT_LANGUAGE_HEADER);
        if (languageHeader == null || languageHeader.isBlank()) {
            return null;
        }

        // First language range only: "ar-SA,ar;q=0.9,en;q=0.8" → "ar-SA"
        String primaryRange = languageHeader.split(",", 2)[0];
        // Drop quality factor: "ar;q=0.9" → "ar"
        String languageTag = primaryRange.split(";", 2)[0].trim();
        if (languageTag.isEmpty() || "*".equals(languageTag)) {
            return null;
        }
        return languageTag;
    }

    /**
     * Resolves text direction from the request locale (SKB §8.8).
     *
     * <p><strong>Update {@code RequestContextFilter} to resolve text direction from locale.</strong>
     *
     * <ul>
     *   <li>Arabic locales ({@code ar}, {@code ar-SA}, …) → {@link ApiMeta#DIRECTION_RTL}
     *   <li>English locales ({@code en}, {@code en-US}, …) → {@link ApiMeta#DIRECTION_LTR}
     *   <li>Missing / blank / non-Arabic locales → {@link ApiMeta#DIRECTION_LTR} (default)
     * </ul>
     *
     * <p>Uses {@link ApiMeta#directionForLocale(String)} so filter, {@link ApiMeta}, and
     * {@link RequestContext} stay aligned on the same LTR/RTL rules.
     */
    String resolveTextDirectionFromLocale(String locale) {
        return ApiMeta.directionForLocale(locale);
    }

    /**
     * Exposes the configured {@link ClientIpResolver} for tests and diagnostics.
     */
    public ClientIpResolver clientIpResolver() {
        return clientIpResolver;
    }

    /**
     * Exposes the configured {@link UserAgentCapture} for tests and diagnostics.
     */
    public UserAgentCapture userAgentCapture() {
        return userAgentCapture;
    }
}
