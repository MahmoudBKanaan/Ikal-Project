package com.ikal.ops.common.ratelimit;

import com.ikal.ops.common.exception.RateLimitException.RateLimitCategory;
import java.time.Duration;
import java.util.Objects;

/** Immutable fixed-window policy shared by API, form, OTP, upload, and integration boundaries. */
public record RateLimitPolicy(
        int maximumRequests,
        Duration window,
        RateLimitCategory category,
        boolean failClosed) {

    public RateLimitPolicy {
        if (maximumRequests < 1) {
            throw new IllegalArgumentException("maximumRequests must be positive");
        }
        if (window == null || window.isZero() || window.isNegative()) {
            throw new IllegalArgumentException("window must be positive");
        }
        category = Objects.requireNonNull(category, "category is required");
    }
}
