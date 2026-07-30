package com.ikal.ops.common.ratelimit;

import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.common.exception.RateLimitException.RateLimitCategory;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Broad abuse ceiling for every anonymous public API route. */
@Component
public class PublicApiRateLimitInterceptor implements HandlerInterceptor {
    private final RateLimiter rateLimiter;
    private final RateLimitPolicy policy;

    public PublicApiRateLimitInterceptor(
            RateLimiter rateLimiter,
            @Value("${ikal.rate-limit.public-api.maximum-requests:300}") int maximumRequests,
            @Value("${ikal.rate-limit.public-api.window:PT1M}") Duration window) {
        this.rateLimiter = Objects.requireNonNull(rateLimiter, "rateLimiter is required");
        this.policy = new RateLimitPolicy(
                maximumRequests, window, RateLimitCategory.GENERIC, false);
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request, HttpServletResponse response, Object handler) {
        String clientIp = RequestContextHolder.get()
                .map(context -> context.ipAddress())
                .filter(ip -> !ip.isBlank())
                .orElseGet(request::getRemoteAddr);
        rateLimiter.consume("public-api.ip", clientIp, policy);
        return true;
    }
}
