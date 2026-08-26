package com.ikal.ops.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Gives anonymous published reads a short browser freshness window.
 *
 * <p>The window matches the Public SPA query cache: navigation can reuse a recent response, while
 * stale data is revalidated against the backend after 30 seconds. Writes and authenticated APIs
 * retain Spring Security's no-store defaults.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public final class PublicReadCacheHeaderFilter extends OncePerRequestFilter {

    static final String PUBLIC_READ_CACHE_CONTROL = "public, max-age=30, must-revalidate";
    private static final String PUBLIC_API_PREFIX = "/api/v1/public/";

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!HttpMethod.GET.matches(request.getMethod())) {
            return true;
        }
        String contextPath = request.getContextPath();
        String requestPath = request.getRequestURI().substring(contextPath.length());
        return !requestPath.startsWith(PUBLIC_API_PREFIX);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        // Set before Spring Security's cache writer runs; it preserves an explicit policy.
        response.setHeader(HttpHeaders.CACHE_CONTROL, PUBLIC_READ_CACHE_CONTROL);
        response.addHeader(HttpHeaders.VARY, HttpHeaders.ACCEPT_LANGUAGE);
        filterChain.doFilter(request, response);
    }
}
