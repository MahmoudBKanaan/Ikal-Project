package com.ikal.ops.common.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.RateLimitException;
import com.ikal.ops.common.exception.RateLimitException.RateLimitCategory;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.context.ApplicationEventPublisher;
import com.ikal.ops.common.event.ApiAbuseDetectedEvent;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class RedisRateLimiterTest {

    @Mock private StringRedisTemplate redisTemplate;
    private RedisRateLimiter limiter;

    @BeforeEach
    void setUp() {
        limiter = new RedisRateLimiter(redisTemplate, 100, Duration.ofMinutes(1), false);
    }

    @Test
    void hashesSensitiveSubjectInBucketKey() {
        String key = limiter.key("public-form", "203.0.113.10|device-secret");

        assertThat(key).startsWith("ikal:rate-limit:public-form:")
                .doesNotContain("203.0.113.10")
                .doesNotContain("device-secret");
        assertThat(key.substring(key.lastIndexOf(':') + 1)).hasSize(64);
    }

    @Test
    void atomicallyAllowsMaximumAndRejectsNextRequestWithPolicyCategory() {
        RateLimitPolicy policy = new RateLimitPolicy(
                2, Duration.ofMinutes(5), RateLimitCategory.PUBLIC_FORM, true);
        String key = limiter.key("contact-form", "203.0.113.10");
        when(redisTemplate.execute(any(RedisScript.class), eq(List.of(key)), eq("300")))
                .thenReturn(1L, 2L, 3L);

        limiter.consume("contact-form", "203.0.113.10", policy);
        limiter.consume("contact-form", "203.0.113.10", policy);
        assertThatThrownBy(() -> limiter.consume("contact-form", "203.0.113.10", policy))
                .isInstanceOfSatisfying(RateLimitException.class, exception ->
                        assertThat(exception.category()).contains(RateLimitCategory.PUBLIC_FORM));
    }

    @Test
    void sensitivePolicyFailsClosedWhenRedisIsUnavailable() {
        RateLimitPolicy policy = new RateLimitPolicy(
                5, Duration.ofMinutes(1), RateLimitCategory.OTP, true);
        when(redisTemplate.execute(any(RedisScript.class), any(List.class), any(String.class)))
                .thenThrow(new RedisConnectionFailureException("unavailable"));

        assertThatThrownBy(() -> limiter.consume("otp-request", "+966500000000", policy))
                .isInstanceOf(RateLimitException.class);
    }

    @Test
    void availabilityPolicyFailsOpenWhenRedisIsUnavailable() {
        RateLimitPolicy policy = new RateLimitPolicy(
                20, Duration.ofMinutes(1), RateLimitCategory.GENERIC, false);
        when(redisTemplate.execute(any(RedisScript.class), any(List.class), any(String.class)))
                .thenThrow(new RedisConnectionFailureException("unavailable"));

        limiter.consume("catalog-read", "anonymous", policy);
    }

    @Test
    void rejectsUnsafeNamespaceAndBlankSubject() {
        assertThatThrownBy(() -> limiter.consume("../otp", "subject"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> limiter.consume("otp", " "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void publishesSafeApiAbuseEventWhenThresholdIsExceeded() {
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        RedisRateLimiter publishingLimiter =
                new RedisRateLimiter(redisTemplate, 100, Duration.ofMinutes(1), false, publisher);
        RateLimitPolicy policy = new RateLimitPolicy(1, Duration.ofMinutes(1), RateLimitCategory.LOGIN, true);
        String key = publishingLimiter.key("login", "private-user@example.com");
        when(redisTemplate.execute(any(RedisScript.class), eq(List.of(key)), eq("60"))).thenReturn(2L);

        assertThatThrownBy(() -> publishingLimiter.consume("login", "private-user@example.com", policy))
                .isInstanceOf(RateLimitException.class);

        verify(publisher).publishEvent(new ApiAbuseDetectedEvent(
                ApiAbuseDetectedEvent.Type.RATE_LIMIT_EXCEEDED));
    }

    @Test
    void bucketKeysAreDeterministicAndIsolatedByNamespaceAndSubject() {
        assertThat(limiter.key("login", "same-subject"))
                .isEqualTo(limiter.key("LOGIN", " same-subject "))
                .isNotEqualTo(limiter.key("otp", "same-subject"))
                .isNotEqualTo(limiter.key("login", "different-subject"));
    }

    @Test
    void nullRedisScriptResultFailsClosedWithoutMislabelingInfrastructureAsAbuse() {
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        RedisRateLimiter publishingLimiter =
                new RedisRateLimiter(redisTemplate, 100, Duration.ofMinutes(1), false, publisher);
        RateLimitPolicy policy = new RateLimitPolicy(5, Duration.ofMinutes(1), RateLimitCategory.OTP, true);
        String key = publishingLimiter.key("otp", "+966500000000");
        when(redisTemplate.execute(any(RedisScript.class), eq(List.of(key)), eq("60"))).thenReturn(null);

        assertThatThrownBy(() -> publishingLimiter.consume("otp", "+966500000000", policy))
                .isInstanceOf(RateLimitException.class);
        verifyNoInteractions(publisher);
    }

    @Test
    void redisOutageDoesNotPublishFalseApiAbuseEvent() {
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        RedisRateLimiter publishingLimiter =
                new RedisRateLimiter(redisTemplate, 100, Duration.ofMinutes(1), false, publisher);
        RateLimitPolicy policy = new RateLimitPolicy(5, Duration.ofMinutes(1), RateLimitCategory.LOGIN, true);
        when(redisTemplate.execute(any(RedisScript.class), any(List.class), any(String.class)))
                .thenThrow(new RedisConnectionFailureException("unavailable"));

        assertThatThrownBy(() -> publishingLimiter.consume("login", "private-user", policy))
                .isInstanceOf(RateLimitException.class);
        verifyNoInteractions(publisher);
    }
}
