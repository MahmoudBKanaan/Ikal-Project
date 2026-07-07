package com.ikal.ops.common.context;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestContextFilter extends OncePerRequestFilter {

    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    public static final String REQUEST_ID_MDC_KEY = "requestId";
    private static final String FORWARDED_FOR_HEADER = "X-Forwarded-For";
    private static final String USER_AGENT_HEADER = "User-Agent";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        RequestContext context = RequestContext.anonymous(
                resolveRequestId(request),
                resolveLocale(request),
                resolveIpAddress(request),
                request.getHeader(USER_AGENT_HEADER));

        RequestContextHolder.set(context);
        MDC.put(REQUEST_ID_MDC_KEY, context.requestId().toString());
        response.setHeader(REQUEST_ID_HEADER, context.requestId().toString());
        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(REQUEST_ID_MDC_KEY);
            RequestContextHolder.clear();
        }
    }

    private UUID resolveRequestId(HttpServletRequest request) {
        String requestId = request.getHeader(REQUEST_ID_HEADER);
        if (requestId == null || requestId.isBlank()) {
            return UUID.randomUUID();
        }
        try {
            return UUID.fromString(requestId);
        } catch (IllegalArgumentException ignored) {
            return UUID.randomUUID();
        }
    }

    private String resolveLocale(HttpServletRequest request) {
        String languageHeader = request.getHeader("Accept-Language");
        if (languageHeader == null || languageHeader.isBlank()) {
            return null;
        }
        return languageHeader.split(",")[0].split(";")[0];
    }

    private String resolveIpAddress(HttpServletRequest request) {
        String forwardedFor = request.getHeader(FORWARDED_FOR_HEADER);
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0];
        }
        return request.getRemoteAddr();
    }
}
