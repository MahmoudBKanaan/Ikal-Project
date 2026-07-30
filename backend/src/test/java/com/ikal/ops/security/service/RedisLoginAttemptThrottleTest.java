package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.RateLimitException;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

@ExtendWith(MockitoExtension.class)
class RedisLoginAttemptThrottleTest {
    @Mock private StringRedisTemplate redisTemplate;
    @Mock private ValueOperations<String, String> valueOperations;
    private RedisLoginAttemptThrottle throttle;

    @BeforeEach
    void setUp() {
        throttle = new RedisLoginAttemptThrottle(redisTemplate, 5, Duration.ofMinutes(15));
        org.mockito.Mockito.lenient()
                .when(redisTemplate.opsForValue())
                .thenReturn(valueOperations);
    }

    @Test
    void usesSha256BucketKeyWithoutEmailAddress() {
        String key = throttle.key("user@example.com");
        assertThat(key).startsWith("ikal:security:login-attempt:")
                .doesNotContain("user@example.com");
        assertThat(key.substring(key.lastIndexOf(':') + 1)).hasSize(64);
    }

    @Test
    void allowsBelowThresholdAndRejectsAtThreshold() {
        String key = throttle.key("user@example.com");
        when(valueOperations.get(key)).thenReturn("4", "5");
        throttle.assertAllowed("user@example.com");
        assertThatThrownBy(() -> throttle.assertAllowed("user@example.com"))
                .isInstanceOf(RateLimitException.class);
    }

    @Test
    void incrementsAtomicallyWithWindowAndThrottlesFifthFailure() {
        String key = throttle.key("user@example.com");
        when(redisTemplate.execute(
                any(RedisScript.class), eq(List.of(key)), eq("900")))
                .thenReturn(4L, 5L);

        throttle.recordFailure("user@example.com");
        assertThatThrownBy(() -> throttle.recordFailure("user@example.com"))
                .isInstanceOf(RateLimitException.class);
    }

    @Test
    void successfulLoginDeletesFailureBucket() {
        String key = throttle.key("user@example.com");
        throttle.recordSuccess("user@example.com");
        verify(redisTemplate).delete(key);
    }

    @Test
    void failsClosedWhenRedisIsUnavailable() {
        when(valueOperations.get(any())).thenThrow(new RedisConnectionFailureException("unavailable"));
        assertThatThrownBy(() -> throttle.assertAllowed("user@example.com"))
                .isInstanceOf(RateLimitException.class);
    }
}
