package com.ikal.ops.common.ratelimit;

import com.ikal.ops.common.event.ApiAbuseDetectedEvent;
import com.ikal.ops.common.exception.RateLimitException;
import com.ikal.ops.common.exception.RateLimitException.RateLimitCategory;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Redis-backed fixed-window rate limiter with atomic increment and initial expiry.
 * Raw IPs, user IDs, emails, phone numbers, and device fingerprints never appear in Redis keys.
 */
@Service
public class RedisRateLimiter implements RateLimiter {

    private static final String KEY_PREFIX = "ikal:rate-limit:";
    private static final DefaultRedisScript<Long> INCREMENT_WITH_TTL = new DefaultRedisScript<>(
            "local n=redis.call('INCR',KEYS[1]); "
                    + "if n==1 then redis.call('EXPIRE',KEYS[1],ARGV[1]); end; return n;",
            Long.class);

    private final StringRedisTemplate redisTemplate;
    private final RateLimitPolicy defaultPolicy;
    private final ApplicationEventPublisher eventPublisher;

    @Autowired
    public RedisRateLimiter(
            StringRedisTemplate redisTemplate,
            @Value("${ikal.rate-limit.default.maximum-requests:100}") int maximumRequests,
            @Value("${ikal.rate-limit.default.window:PT1M}") Duration window,
            @Value("${ikal.rate-limit.default.fail-closed:false}") boolean failClosed,
            ApplicationEventPublisher eventPublisher) {
        this.redisTemplate = Objects.requireNonNull(redisTemplate, "redisTemplate is required");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher is required");
        this.defaultPolicy = new RateLimitPolicy(
                maximumRequests, window, RateLimitCategory.GENERIC, failClosed);
    }

    RedisRateLimiter(StringRedisTemplate redisTemplate, int maximumRequests, Duration window, boolean failClosed) {
        this(redisTemplate, maximumRequests, window, failClosed, event -> { });
    }

    /** Consumes one request using the environment-configured generic policy. */
    public void consume(String namespace, String subject) {
        consume(namespace, subject, defaultPolicy);
    }

    @Override
    public void consume(String namespace, String subject, RateLimitPolicy policy) {
        Objects.requireNonNull(policy, "policy is required");
        try {
            Long count = redisTemplate.execute(
                    INCREMENT_WITH_TTL,
                    List.of(key(namespace, subject)),
                    Long.toString(Math.max(1, policy.window().toSeconds())));
            if (count == null || count > policy.maximumRequests()) {
                if (count != null) {
                    eventPublisher.publishEvent(new ApiAbuseDetectedEvent(
                            ApiAbuseDetectedEvent.Type.RATE_LIMIT_EXCEEDED));
                }
                throw RateLimitException.of(policy.category());
            }
        } catch (RateLimitException exception) {
            throw exception;
        } catch (RedisConnectionFailureException exception) {
            if (policy.failClosed()) {
                throw RateLimitException.of(policy.category());
            }
            // Availability-oriented policies intentionally fail open.
        }
    }

    String key(String namespace, String subject) {
        if (!StringUtils.hasText(namespace)
                || !namespace.trim().matches("[a-zA-Z][a-zA-Z0-9._-]{1,63}")) {
            throw new IllegalArgumentException("namespace must be a stable rate-limit identifier");
        }
        if (!StringUtils.hasText(subject)) {
            throw new IllegalArgumentException("subject is required");
        }
        String normalizedNamespace = namespace.trim().toLowerCase(Locale.ROOT);
        return KEY_PREFIX + normalizedNamespace + ":" + sha256(subject.trim());
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
