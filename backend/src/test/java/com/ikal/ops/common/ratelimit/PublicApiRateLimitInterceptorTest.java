package com.ikal.ops.common.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.common.exception.RateLimitException;
import com.ikal.ops.common.exception.RateLimitException.RateLimitCategory;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

@ExtendWith(MockitoExtension.class)
class PublicApiRateLimitInterceptorTest {
    @Mock private RateLimiter rateLimiter;

    @AfterEach
    void clearContext() {
        RequestContextHolder.clear();
    }

    @Test
    void consumesSharedPublicApiBucketUsingResolvedClientIp() {
        RequestContextHolder.set(RequestContext.anonymous(
                UUID.randomUUID(), "en", "203.0.113.10", "test-agent"));
        PublicApiRateLimitInterceptor interceptor = new PublicApiRateLimitInterceptor(
                rateLimiter, 300, Duration.ofMinutes(1));
        ArgumentCaptor<RateLimitPolicy> policy = ArgumentCaptor.forClass(RateLimitPolicy.class);

        assertThat(interceptor.preHandle(new MockHttpServletRequest(),
                new MockHttpServletResponse(), new Object())).isTrue();

        verify(rateLimiter).consume(eq("public-api.ip"), eq("203.0.113.10"), policy.capture());
        assertThat(policy.getValue().maximumRequests()).isEqualTo(300);
        assertThat(policy.getValue().window()).isEqualTo(Duration.ofMinutes(1));
        assertThat(policy.getValue().category()).isEqualTo(RateLimitCategory.GENERIC);
        assertThat(policy.getValue().failClosed()).isFalse();
    }

    @Test
    void fallsBackToServletRemoteAddressWhenRequestContextIsUnavailable() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("198.51.100.20");
        PublicApiRateLimitInterceptor interceptor = new PublicApiRateLimitInterceptor(
                rateLimiter, 100, Duration.ofSeconds(30));

        interceptor.preHandle(request, new MockHttpServletResponse(), new Object());

        verify(rateLimiter).consume(eq("public-api.ip"), eq("198.51.100.20"),
                org.mockito.ArgumentMatchers.any(RateLimitPolicy.class));
    }

    @Test
    void ignoresUntrustedForwardingHeaderWhenChoosingRateLimitSubject() {
        RequestContextHolder.set(RequestContext.anonymous(
                UUID.randomUUID(), "en", "203.0.113.40", "test-agent"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("198.51.100.40");
        request.addHeader("X-Forwarded-For", "192.0.2.250");
        PublicApiRateLimitInterceptor interceptor = new PublicApiRateLimitInterceptor(
                rateLimiter, 300, Duration.ofMinutes(1));

        interceptor.preHandle(request, new MockHttpServletResponse(), new Object());

        verify(rateLimiter).consume(eq("public-api.ip"), eq("203.0.113.40"),
                org.mockito.ArgumentMatchers.any(RateLimitPolicy.class));
    }

    @Test
    void exhaustedPublicBucketStopsRequestBeforeControllerDispatch() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("198.51.100.50");
        doThrow(RateLimitException.generic()).when(rateLimiter).consume(
                eq("public-api.ip"), eq("198.51.100.50"),
                org.mockito.ArgumentMatchers.any(RateLimitPolicy.class));
        PublicApiRateLimitInterceptor interceptor = new PublicApiRateLimitInterceptor(
                rateLimiter, 1, Duration.ofMinutes(1));

        assertThatThrownBy(() -> interceptor.preHandle(
                request, new MockHttpServletResponse(), new Object()))
                .isInstanceOf(RateLimitException.class)
                .hasMessageNotContaining("198.51.100.50")
                .hasMessageNotContaining("public-api.ip");
    }
}
