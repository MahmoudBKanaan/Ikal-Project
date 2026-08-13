package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import com.ikal.ops.common.exception.RateLimitException.RateLimitCategory;
import com.ikal.ops.common.ratelimit.RateLimitPolicy;
import com.ikal.ops.common.ratelimit.RateLimiter;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LoginEndpointRateLimitsTest {

    @Mock private RateLimiter rateLimiter;
    private LoginEndpointRateLimits limits;

    @BeforeEach
    void setUp() {
        limits = new LoginEndpointRateLimits(
                rateLimiter,
                5, Duration.ofMinutes(15),
                12, Duration.ofMinutes(10),
                20, Duration.ofMinutes(5),
                25, Duration.ofMinutes(6));
    }

    @Test
    void passwordLoginChannelsHaveSeparateNormalizedEmailAndIpBuckets() {
        limits.internalLogin(" Admin@Ikal.SA ", " 203.0.113.10 ");
        limits.customerLogin(" Customer@Example.COM ", "203.0.113.10");

        verify(rateLimiter).consume(
                eq("login.internal.email"), eq("admin@ikal.sa"), any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                eq("login.internal.ip"), eq("203.0.113.10"), any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                eq("login.customer.identifier"), eq("customer@example.com"), any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                eq("login.customer.ip"), eq("203.0.113.10"), any(RateLimitPolicy.class));
    }

    @Test
    void oauthProvidersHaveSeparateIpBucketsWithoutTokenSubjects() {
        limits.googleLogin("203.0.113.10");
        limits.appleLogin("203.0.113.10");

        verify(rateLimiter).consume(
                eq("login.google.ip"), eq("203.0.113.10"), any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                eq("login.apple.ip"), eq("203.0.113.10"), any(RateLimitPolicy.class));
    }

    @Test
    void everyLoginChannelUsesIndependentFailClosedLoginPolicy() {
        limits.internalLogin("admin@ikal.sa", "203.0.113.10");
        limits.customerLogin("customer@example.com", "203.0.113.10");
        limits.googleLogin("203.0.113.10");
        limits.appleLogin("203.0.113.10");
        ArgumentCaptor<RateLimitPolicy> policies = ArgumentCaptor.forClass(RateLimitPolicy.class);

        verify(rateLimiter, org.mockito.Mockito.times(6)).consume(any(), any(), policies.capture());

        assertThat(policies.getAllValues())
                .allSatisfy(policy -> {
                    assertThat(policy.category()).isEqualTo(RateLimitCategory.LOGIN);
                    assertThat(policy.failClosed()).isTrue();
                });
        assertThat(policies.getAllValues())
                .extracting(RateLimitPolicy::maximumRequests)
                .containsExactly(5, 5, 12, 12, 20, 25);
        assertThat(policies.getAllValues().get(0).window()).isEqualTo(Duration.ofMinutes(15));
        assertThat(policies.getAllValues().get(2).window()).isEqualTo(Duration.ofMinutes(10));
        assertThat(policies.getAllValues().get(4).window()).isEqualTo(Duration.ofMinutes(5));
        assertThat(policies.getAllValues().get(5).window()).isEqualTo(Duration.ofMinutes(6));
    }
}
