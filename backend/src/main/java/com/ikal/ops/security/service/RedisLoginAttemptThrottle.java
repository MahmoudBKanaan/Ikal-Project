package com.ikal.ops.security.service;

import com.ikal.ops.common.exception.RateLimitException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** Redis-backed fixed-window throttle. Raw email/phone identifiers are never used in Redis keys. */
@Service
public class RedisLoginAttemptThrottle implements LoginAttemptThrottle {
    private static final String KEY_PREFIX = "ikal:security:login-attempt:";
    private static final DefaultRedisScript<Long> INCREMENT_WITH_TTL = new DefaultRedisScript<>(
            "local n=redis.call('INCR',KEYS[1]); "
                    + "if n==1 then redis.call('EXPIRE',KEYS[1],ARGV[1]); end; return n;",
            Long.class);

    private final StringRedisTemplate redisTemplate;
    private final int maximumFailures;
    private final Duration window;

    public RedisLoginAttemptThrottle(
            StringRedisTemplate redisTemplate,
            @Value("${ikal.auth.login-throttle.maximum-failures:5}") int maximumFailures,
            @Value("${ikal.auth.login-throttle.window:PT15M}") Duration window) {
        this.redisTemplate = Objects.requireNonNull(redisTemplate, "redisTemplate is required");
        if (maximumFailures < 1) throw new IllegalArgumentException("maximumFailures must be positive");
        if (window == null || window.isZero() || window.isNegative()) {
            throw new IllegalArgumentException("window must be positive");
        }
        this.maximumFailures = maximumFailures;
        this.window = window;
    }

    @Override
    public void assertAllowed(String normalizedLogin) {
        try {
            String value = redisTemplate.opsForValue().get(key(normalizedLogin));
            if (value != null && Long.parseLong(value) >= maximumFailures) throw RateLimitException.login();
        } catch (RateLimitException exception) {
            throw exception;
        } catch (RedisConnectionFailureException | NumberFormatException exception) {
            // Authentication throttling fails closed when its security state cannot be trusted.
            throw RateLimitException.login();
        }
    }

    @Override
    public void recordFailure(String normalizedLogin) {
        try {
            Long failures = redisTemplate.execute(
                    INCREMENT_WITH_TTL, List.of(key(normalizedLogin)), Long.toString(window.toSeconds()));
            if (failures == null || failures >= maximumFailures) throw RateLimitException.login();
        } catch (RateLimitException exception) {
            throw exception;
        } catch (RedisConnectionFailureException exception) {
            throw RateLimitException.login();
        }
    }

    @Override
    public void recordSuccess(String normalizedLogin) {
        try {
            redisTemplate.delete(key(normalizedLogin));
        } catch (RedisConnectionFailureException exception) {
            throw RateLimitException.login();
        }
    }

    String key(String normalizedLogin) {
        if (!StringUtils.hasText(normalizedLogin)) throw new IllegalArgumentException("normalizedLogin is required");
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(normalizedLogin.trim().getBytes(StandardCharsets.UTF_8));
            return KEY_PREFIX + HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
